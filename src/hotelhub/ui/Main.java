package hotelhub.ui;

import com.thirdparty.GlobalPayGateway;
import com.thirdparty.PayFastClient;
import hotelhub.booking.Booking;
import hotelhub.booking.BookingService;
import hotelhub.command.CommandHistory;
import hotelhub.domain.HotelException;
import hotelhub.domain.Membership;
import hotelhub.operations.*;
import hotelhub.payment.*;
import hotelhub.pricing.*;
import hotelhub.repository.InMemoryRepository;
import hotelhub.repository.Repository;
import hotelhub.room.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Scanner;
import java.util.function.Consumer;

public final class Main {
    private Main() {}

    public static void main(String[] args) {
        try {
            List<String> roomLines = Files.readAllLines(Path.of("rooms.txt"));
            Properties config = new Properties();
            try (var reader = Files.newBufferedReader(Path.of("hotel.properties"))) {
                config.load(reader);
            }
            var pricing = pricingPolicies();
            var gateways = paymentGateways(config.getProperty("currency", "USD"));
            var acceptance = new AcceptanceScenarios(roomLines, System.out::println);
            if (List.of(args).equals(List.of("--acceptance"))) {
                if (!acceptance.run()) System.exit(1);
                return;
            }
            HotelSession hotel = session(roomLines, Clock.systemDefaultZone(), System.out::println,
                    choice(pricing, config.getProperty("pricing", "standard")),
                    choice(gateways, config.getProperty("payment", "payfast")));
            try (Scanner input = new Scanner(System.in)) {
                new Console(hotel, input, System.out, pricing, gateways, acceptance).run();
            }
        } catch (IOException | HotelException error) {
            System.err.println("HotelHub could not start: " + error.getMessage());
            System.exit(1);
        }
    }

    static RoomLoader roomLoader() {
        return new RoomLoader(Map.of("SINGLE", new SingleRoomFactory(),
                "DOUBLE", new DoubleRoomFactory(), "SUITE", new SuiteRoomFactory()));
    }

    static Map<String, PricingPolicy> pricingPolicies() {
        return Map.of("standard", new StandardPricing(), "ramadan", new RamadanPricing());
    }

    static Map<String, PaymentGateway> paymentGateways(String currency) {
        return Map.of("payfast", new PayFastAdapter(new PayFastClient(), "demo-merchant", currency),
                "globalpay", new GlobalPayAdapter(new GlobalPayGateway(), "demo-token", currency));
    }

    static <T> T choice(Map<String, T> choices, String key) {
        T result = choices.get(key.strip().toLowerCase(java.util.Locale.ROOT));
        if (result == null) throw new HotelException("Choose one of " + choices.keySet());
        return result;
    }

    static HotelSession session(List<String> roomLines, Clock clock, Consumer<String> output,
                                PricingPolicy pricing, PaymentGateway gateway) {
        Repository<Room> rooms = new InMemoryRepository<>();
        Repository<Booking> bookings = new InMemoryRepository<>();
        Repository<HousekeepingTask> tasks = new InMemoryRepository<>();
        AuditLog audit = new AuditLog(clock);
        HousekeepingService housekeeping = new HousekeepingService(rooms, tasks, audit);
        for (Room room : roomLoader().load(roomLines)) {
            rooms.save(room.number(), room);
            if (room.status() == RoomStatus.DIRTY) housekeeping.enqueue(room.number(), 0);
        }
        EventPublisher publisher = new EventPublisher(audit::record);
        publisher.register(new HousekeepingObserver(housekeeping));
        publisher.register(new AuditObserver(audit));
        publisher.register(new EmailObserver(output));
        publisher.register(new SmsObserver(output));
        RefundPolicy standard = new StandardRefund();
        var refunds = Map.of(Membership.REGULAR, standard, Membership.SILVER, standard,
                Membership.GOLD, new GoldRefund());
        BookingService service = new BookingService(bookings, rooms, publisher, housekeeping, clock,
                refunds, pricing, gateway);
        return new HotelSession(service, housekeeping, new ReportService(rooms, bookings),
                new CommandHistory(audit), audit);
    }

    static Clock fixed(String date) {
        return Clock.fixed(Instant.parse(date + "T12:00:00Z"), ZoneOffset.UTC);
    }
}
