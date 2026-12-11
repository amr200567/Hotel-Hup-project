package hotelhub.ui;

import hotelhub.booking.Booking;
import hotelhub.booking.BookingStatus;
import hotelhub.booking.InvalidStateTransitionException;
import hotelhub.booking.RoomNotAvailableException;
import hotelhub.command.CancelBookingCommand;
import hotelhub.command.CheckInCommand;
import hotelhub.command.CheckOutCommand;
import hotelhub.command.CreateBookingCommand;
import hotelhub.domain.*;
import hotelhub.payment.*;
import hotelhub.pricing.*;
import hotelhub.repository.InMemoryRepository;
import hotelhub.room.RoomStatus;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

public final class RegressionTests {
    private final List<String> rooms;
    private int passed;
    private int failed;

    private RegressionTests(List<String> rooms) { this.rooms = rooms; }

    public static void main(String[] args) throws Exception {
        RegressionTests tests = new RegressionTests(Files.readAllLines(Path.of("rooms.txt")));
        tests.run();
        System.out.println("Regression cases: " + tests.passed + "/" + (tests.passed + tests.failed) + " passed.");
        if (tests.failed > 0) System.exit(1);
    }

    private void run() {
        test("Invalid email and missing guest fields", () -> {
            rejects(HotelException.class, () -> new Email("a..b@mail.com"));
            rejects(HotelException.class, () -> new Guest(" ", new Email("a@mail.com"), Optional.empty(), Membership.GOLD));
            rejects(HotelException.class, () -> new Guest("A", null, Optional.empty(), Membership.GOLD));
            rejects(HotelException.class, () -> new Guest("A", new Email("a@mail.com"), Optional.empty(), null));
            equal(Optional.empty(), new Guest(" A ", new Email("a@mail.com"), Optional.of(" "), Membership.REGULAR).phone());
        });
        test("Required booking fields and invalid date ranges", () -> {
            var hotel = hotel("2026-03-10");
            rejects(HotelException.class, () -> hotel.bookings().create(new Booking.Builder()));
            rejects(HotelException.class, () -> dates("2026-03-10", 0));
            rejects(HotelException.class, () -> dates("2026-03-10", -1));
            rejects(HotelException.class, () -> new DateRange(null, LocalDate.now(Main.fixed("2026-03-10"))));
        });
        test("Malformed and duplicate room definitions", () -> {
            var loader = Main.roomLoader();
            rejects(HotelException.class, () -> loader.load(List.of("SINGLE;1", "DOUBLE;1")));
            rejects(HotelException.class, () -> loader.load(List.of("SINGLE;1;UNKNOWN")));
            rejects(HotelException.class, () -> loader.load(List.of("SINGLE;0")));
            rejects(HotelException.class, () -> loader.load(List.of("TWIN;1")));
            rejects(HotelException.class, () -> loader.load(List.of("SINGLE;1;;")));
        });
        test("Conflicts, adjacent dates and maintenance", () -> {
            var hotel = hotel("2026-03-10");
            create(hotel, 101, "2026-03-10", 3);
            rejects(RoomNotAvailableException.class, () -> create(hotel, 101, "2026-03-12", 2));
            create(hotel, 101, "2026-03-13", 2);
            rejects(RoomNotAvailableException.class, () -> create(hotel, 302, "2026-03-10", 2));
        });
        test("Dirty room must be cleaned before check-in", () -> {
            var hotel = Main.session(List.of("SINGLE;1;DIRTY"), Main.fixed("2026-03-10"), ignored -> {},
                    new StandardPricing(), new TrialGateway());
            Booking booking = create(hotel, 1, "2026-03-10", 1);
            hotel.bookings().pay(booking.id());
            rejects(HotelException.class, () -> hotel.bookings().checkIn(booking.id()));
            equal(BookingStatus.CONFIRMED, booking.status());
            hotel.housekeeping().clean(1);
            hotel.bookings().checkIn(booking.id());
            equal(RoomStatus.OCCUPIED, booking.room().status());
        });
        test("Occupied room and wrong date cannot check in", () -> {
            var hotel = Main.session(List.of("SINGLE;1;OCCUPIED"), Main.fixed("2026-03-10"), ignored -> {},
                    new StandardPricing(), new TrialGateway());
            Booking today = create(hotel, 1, "2026-03-10", 1);
            Booking tomorrow = create(hotel, 1, "2026-03-11", 1);
            hotel.bookings().pay(today.id());
            hotel.bookings().pay(tomorrow.id());
            rejects(HotelException.class, () -> hotel.bookings().checkIn(today.id()));
            rejects(InvalidStateTransitionException.class, () -> hotel.bookings().checkIn(tomorrow.id()));
            rejects(InvalidStateTransitionException.class, () -> hotel.bookings().checkOut(today.id()));
        });
        test("Exact SDK limits and one cent above", () -> {
            var providers = Main.paymentGateways("USD");
            providers.get("payfast").charge(1, money("5000.00"));
            providers.get("globalpay").charge(2, money("3000.00"));
            rejects(PaymentException.class, () -> providers.get("payfast").charge(1, money("5000.01")));
            rejects(PaymentException.class, () -> providers.get("globalpay").charge(2, money("3000.01")));
        });
        test("Declined payment can retry once without duplicate charge", () -> {
            TrialGateway first = new TrialGateway();
            TrialGateway second = new TrialGateway();
            first.failCharge = true;
            var hotel = hotel("2026-03-10", first);
            Booking booking = create(hotel, 101, "2026-03-10", 3);
            rejects(PaymentException.class, () -> hotel.bookings().pay(booking.id()));
            equal(BookingStatus.PENDING, booking.status());
            equal(Optional.empty(), booking.receipt());
            hotel.bookings().useGateway(second);
            hotel.bookings().pay(booking.id());
            rejects(InvalidStateTransitionException.class, () -> hotel.bookings().pay(booking.id()));
            equal(1, second.charges);
        });
        test("Refund failures can retry on original provider without duplicate refund", () -> {
            TrialGateway first = new TrialGateway();
            TrialGateway second = new TrialGateway();
            var hotel = hotel("2026-03-01", first);
            Booking booking = create(hotel, 101, "2026-03-10", 3);
            hotel.bookings().pay(booking.id());
            hotel.bookings().useGateway(second);
            first.failRefund = true;
            rejects(PaymentException.class, () -> hotel.bookings().cancel(booking.id()));
            equal(BookingStatus.CONFIRMED, booking.status());
            equal(Optional.empty(), booking.refund());
            first.failRefund = false;
            hotel.bookings().cancel(booking.id());
            rejects(InvalidStateTransitionException.class, () -> hotel.bookings().cancel(booking.id()));
            equal(1, first.refunds);
            equal(0, second.refunds);
            equal(money("174"), booking.refund().orElseThrow().amount());
        });
        test("Refund day boundaries and HALF_UP partial refund", () -> {
            RefundPolicy standard = new StandardRefund();
            equal(money("0"), standard.calculate(money("100.01"), 1));
            equal(money("50.01"), standard.calculate(money("100.01"), 2));
            equal(money("50.01"), standard.calculate(money("100.01"), 6));
            equal(money("100.01"), standard.calculate(money("100.01"), 7));
            equal(money("100.01"), new GoldRefund().calculate(money("100.01"), -1));
        });
        test("No-show before, on and after check-in; releases dates without refund", () -> {
            var hotel = hotel("2026-03-10");
            Booking before = create(hotel, 101, "2026-03-11", 1);
            Booking onDate = create(hotel, 102, "2026-03-10", 1);
            Booking after = create(hotel, 103, "2026-03-09", 3);
            for (Booking booking : List.of(before, onDate, after)) hotel.bookings().pay(booking.id());
            rejects(InvalidStateTransitionException.class, () -> hotel.bookings().noShow(before.id()));
            hotel.bookings().noShow(onDate.id());
            hotel.bookings().noShow(after.id());
            equal(BookingStatus.NO_SHOW, onDate.status());
            equal(BookingStatus.NO_SHOW, after.status());
            equal(Optional.empty(), after.refund());
            rejects(InvalidStateTransitionException.class, () -> hotel.bookings().cancel(after.id()));
            create(hotel, 103, "2026-03-09", 3);
        });
        test("Strategy switches affect new prices only", () -> {
            var hotel = hotel("2026-03-10");
            Booking before = create(hotel, 101, "2026-03-10", 1);
            hotel.bookings().usePricing(new RamadanPricing());
            Booking after = create(hotel, 102, "2026-03-10", 1);
            equal(money("58"), before.total());
            equal(money("49.30"), after.total());
        });
        test("Decorators commute and calculations round once", () -> {
            var dates = dates("2026-03-10", 2);
            PriceCalculator base = ignored -> new BigDecimal("0.104");
            var first = new ExtraBed(new AirportPickup(new LateCheckout(base)));
            var second = new LateCheckout(new ExtraBed(new AirportPickup(base)));
            equal(first.subtotal(dates), second.subtotal(dates));
            equal(new BigDecimal("75.104"), first.subtotal(dates));
            equal(money("0.12"), new StandardPricing().quote(base, dates, Membership.REGULAR));
            equal(money("0.13"), new StandardPricing().quote(ignored -> new BigDecimal("0.108"), dates, Membership.REGULAR));
        });
        test("Observer failure does not suppress later notifications", () -> {
            var messages = new java.util.ArrayList<String>();
            var publisher = new hotelhub.operations.EventPublisher(messages::add);
            publisher.register(event -> { throw new HotelException("simulated delivery failure"); });
            publisher.register(new hotelhub.operations.EmailObserver(messages::add));
            publisher.register(new hotelhub.operations.SmsObserver(messages::add));
            publisher.publish(new hotelhub.operations.BookingEvent(1, 101, guest(), BookingStatus.CONFIRMED,
                    hotelhub.operations.BookingEvent.Action.PAID));
            equal(2, messages.size());
            equal(true, messages.get(0).contains("delivery failure"));
            equal(true, messages.get(1).startsWith("[EMAIL]"));
        });
        test("Unique checkout tasks and invalid cleaning operations", () -> {
            var hotel = hotel("2026-03-10");
            Booking booking = checkout(hotel);
            hotel.housekeeping().enqueue(101, booking.id());
            equal(1, hotel.housekeeping().tasks().size());
            rejects(HotelException.class, () -> hotel.housekeeping().clean(102));
            rejects(HotelException.class, () -> hotel.housekeeping().clean(999));
            hotel.housekeeping().clean(101);
            rejects(HotelException.class, () -> hotel.housekeeping().clean(101));
        });
        test("Multi-level undo and redo restore check-in and checkout", () -> {
            var hotel = hotel("2026-03-10");
            Booking booking = checkout(hotel);
            hotel.history().undo();
            hotel.history().undo();
            equal(BookingStatus.CONFIRMED, booking.status());
            equal(RoomStatus.AVAILABLE, booking.room().status());
            hotel.history().redo();
            hotel.history().redo();
            equal(BookingStatus.CHECKED_OUT, booking.status());
            equal(RoomStatus.DIRTY, booking.room().status());
            equal(1, hotel.housekeeping().tasks().size());
            equal(2L, hotel.audit().entries().stream().filter(line -> line.contains(" Redo ")).count());
        });
        test("Failed execute preserves redo; successful command clears it", () -> {
            var hotel = hotel("2026-03-10");
            Booking first = create(hotel, 101, "2026-03-10", 1);
            hotel.history().undo();
            rejects(HotelException.class, () -> hotel.history().execute(new CheckInCommand(hotel.bookings(), first.id())));
            hotel.history().redo();
            equal(first.id(), hotel.bookings().booking(first.id()).id());
            hotel.history().undo();
            create(hotel, 102, "2026-03-10", 1);
            rejects(HotelException.class, hotel.history()::redo);
        });
        test("Failed checkout undo after cleaning keeps history intact", () -> {
            var hotel = hotel("2026-03-10");
            Booking booking = checkout(hotel);
            hotel.housekeeping().clean(101);
            rejects(HotelException.class, hotel.history()::undo);
            rejects(HotelException.class, hotel.history()::undo);
            rejects(HotelException.class, hotel.history()::redo);
            equal(BookingStatus.CHECKED_OUT, booking.status());
            equal(RoomStatus.AVAILABLE, booking.room().status());
        });
        test("Failed redo can retry after the conflict is released", () -> {
            var hotel = hotel("2026-03-10");
            Booking first = create(hotel, 101, "2026-03-10", 1);
            hotel.history().undo();
            Booking conflicting = hotel.bookings().create(builder(hotel, 101, "2026-03-10", 1));
            rejects(RoomNotAvailableException.class, hotel.history()::redo);
            hotel.bookings().cancel(conflicting.id());
            hotel.history().redo();
            equal(first.id(), hotel.bookings().booking(first.id()).id());
        });
        test("Undo of unpaid cancellation checks availability", () -> {
            var hotel = hotel("2026-03-10");
            Booking first = create(hotel, 101, "2026-03-10", 1);
            hotel.history().execute(new CancelBookingCommand(hotel.bookings(), first.id()));
            Booking other = hotel.bookings().create(builder(hotel, 101, "2026-03-10", 1));
            rejects(RoomNotAvailableException.class, hotel.history()::undo);
            equal(BookingStatus.CANCELLED, first.status());
            hotel.bookings().cancel(other.id());
            hotel.history().undo();
            equal(BookingStatus.PENDING, first.status());
        });
        test("Zero-refund cancellation can undo without charging again", () -> {
            TrialGateway gateway = new TrialGateway();
            var hotel = hotel("2026-03-10", gateway);
            Booking booking = create(hotel, 101, "2026-03-10", 1);
            hotel.bookings().pay(booking.id());
            hotel.history().execute(new CancelBookingCommand(hotel.bookings(), booking.id()));
            hotel.history().undo();
            equal(BookingStatus.CONFIRMED, booking.status());
            equal(1, gateway.charges);
            equal(0, gateway.refunds);
        });
        test("Refunded cancellation and paid creation cannot undo", () -> {
            var hotel = hotel("2026-03-01");
            Booking booking = create(hotel, 101, "2026-03-10", 1);
            hotel.bookings().pay(booking.id());
            rejects(InvalidStateTransitionException.class, hotel.history()::undo);
            hotel.history().execute(new CancelBookingCommand(hotel.bookings(), booking.id()));
            rejects(HotelException.class, hotel.history()::undo);
            equal(BookingStatus.CANCELLED, booking.status());
        });
        test("Leap-year report, cross-month nights and active revenue states", () -> {
            var hotel = hotel("2028-02-28");
            Booking checkedOut = create(hotel, 101, "2028-02-28", 3);
            Booking checkedIn = create(hotel, 102, "2028-02-28", 1);
            Booking confirmed = create(hotel, 103, "2028-02-29", 1);
            create(hotel, 201, "2028-02-28", 2);
            for (Booking booking : List.of(checkedOut, checkedIn, confirmed)) hotel.bookings().pay(booking.id());
            hotel.bookings().checkIn(checkedOut.id());
            hotel.bookings().checkOut(checkedOut.id());
            hotel.bookings().checkIn(checkedIn.id());
            var feb = hotel.reports().generate(YearMonth.of(2028, 2));
            equal(232L, feb.roomNights());
            equal(4L, feb.bookedNights());
            equal(new BigDecimal("1.72"), feb.occupancyPercent());
            equal(new BigDecimal("290.00"), feb.revenue());
            var mar = hotel.reports().generate(YearMonth.of(2028, 3));
            equal(1L, mar.bookedNights());
            equal(new BigDecimal("0.00"), mar.revenue());
        });
        test("Full and partial refunds use their processing month", () -> {
            var hotel = hotel("2028-02-28");
            Booking partial = create(hotel, 101, "2028-03-02", 1);
            Booking full = create(hotel, 102, "2028-03-06", 1);
            for (Booking booking : List.of(partial, full)) {
                hotel.bookings().pay(booking.id());
                hotel.bookings().cancel(booking.id());
            }
            equal(new BigDecimal("-87.00"), hotel.reports().generate(YearMonth.of(2028, 2)).revenue());
            var march = hotel.reports().generate(YearMonth.of(2028, 3));
            equal(new BigDecimal("0.00"), march.revenue());
            equal(0L, march.bookedNights());
        });
        test("Zero capacity and report export", () -> {
            var hotel = Main.session(List.of(), Main.fixed("2026-03-10"), ignored -> {},
                    new StandardPricing(), new TrialGateway());
            var report = hotel.reports().generate(YearMonth.of(2026, 3));
            equal(new BigDecimal("0.00"), report.occupancyPercent());
            Path file = Files.createTempFile("hotelhub-report", ".txt");
            try {
                hotel.reports().export(report, file);
                equal(report.text(), Files.readString(file));
                rejects(HotelException.class, () -> hotel.reports().export(report, file.resolve("invalid.txt")));
            } finally {
                Files.deleteIfExists(file);
            }
        });
        test("Value equality, immutable repository snapshots and immutable extras", () -> {
            equal(new Email("a@mail.com"), new Email(" a@mail.com "));
            equal(money("1.01"), money("1.005"));
            equal(dates("2026-03-10", 2), dates("2026-03-10", 2));
            var repository = new InMemoryRepository<String>();
            repository.save(1, "one");
            var snapshot = repository.all();
            rejects(UnsupportedOperationException.class, () -> snapshot.add("bad"));
            repository.save(2, "two");
            equal(List.of("one"), snapshot);
            var hotel = hotel("2026-03-10");
            var builder = builder(hotel, 101, "2026-03-10", 1).extra(Extra.EXTRA_BED);
            Booking booking = hotel.bookings().create(builder);
            builder.extra(Extra.LATE_CHECKOUT);
            rejects(UnsupportedOperationException.class, () -> booking.extras().clear());
            equal(1, booking.extras().size());
        });
    }

    private HotelSession hotel(String date) { return hotel(date, new TrialGateway()); }
    private HotelSession hotel(String date, PaymentGateway gateway) {
        return Main.session(rooms, Main.fixed(date), ignored -> {}, new StandardPricing(), gateway);
    }

    private Booking checkout(HotelSession hotel) {
        Booking booking = create(hotel, 101, "2026-03-10", 3);
        hotel.bookings().pay(booking.id());
        hotel.history().execute(new CheckInCommand(hotel.bookings(), booking.id()));
        hotel.history().execute(new CheckOutCommand(hotel.bookings(), booking.id()));
        return booking;
    }

    private Booking create(HotelSession hotel, int room, String date, int nights) {
        var command = new CreateBookingCommand(hotel.bookings(), builder(hotel, room, date, nights));
        hotel.history().execute(command);
        return command.booking();
    }

    private Booking.Builder builder(HotelSession hotel, int room, String date, int nights) {
        return new Booking.Builder().room(hotel.bookings().room(room)).dates(dates(date, nights)).guest(guest());
    }

    private Guest guest() { return new Guest("Guest", new Email("g@mail.com"), Optional.empty(), Membership.REGULAR); }

    private DateRange dates(String date, int nights) {
        LocalDate start = LocalDate.parse(date);
        return new DateRange(start, start.plusDays(nights));
    }

    private Money money(String value) { return new Money(new BigDecimal(value)); }

    private void test(String name, CheckedTest body) {
        try {
            body.run();
            passed++;
            System.out.println("PASS " + name);
        } catch (Exception | AssertionError error) {
            failed++;
            System.out.println("FAIL " + name + " | " + error);
        }
    }

    private void equal(Object expected, Object actual) {
        if (!expected.equals(actual)) throw new AssertionError("Expected " + expected + "; actual " + actual);
    }

    private void rejects(Class<? extends RuntimeException> expected, Runnable body) {
        try {
            body.run();
        } catch (RuntimeException error) {
            if (expected.isInstance(error)) return;
            throw error;
        }
        throw new AssertionError("Expected failure " + expected.getSimpleName());
    }

    @FunctionalInterface
    private interface CheckedTest { void run() throws Exception; }

    private static final class TrialGateway implements PaymentGateway {
        private boolean failCharge;
        private boolean failRefund;
        private int charges;
        private int refunds;

        @Override public String charge(int bookingId, Money amount) {
            if (failCharge) throw new PaymentException("Simulated payment decline.");
            charges++;
            return "test-" + bookingId;
        }

        @Override public void refund(String reference, Money amount) {
            if (failRefund) throw new PaymentException("Simulated refund failure.");
            refunds++;
        }
    }
}
