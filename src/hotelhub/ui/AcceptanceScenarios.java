package hotelhub.ui;

import hotelhub.booking.Booking;
import hotelhub.booking.InvalidStateTransitionException;
import hotelhub.booking.RoomNotAvailableException;
import hotelhub.command.*;
import hotelhub.domain.*;
import hotelhub.operations.HousekeepingTask;
import hotelhub.payment.PaymentException;
import hotelhub.pricing.Extra;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static hotelhub.domain.Membership.*;

final class AcceptanceScenarios {
    private final List<String> roomLines;
    private final Consumer<String> output;
    private int passed;
    private int total;

    AcceptanceScenarios(List<String> roomLines, Consumer<String> output) {
        this.roomLines = List.copyOf(roomLines);
        this.output = output;
    }

    boolean run() {
        passed = 0;
        total = 0;
        pricing();
        payments();
        refunds();
        lifecycle();
        undoRedo();
        output.accept("Appendix A: " + passed + "/" + total + " behavior checks passed.");
        return passed == total;
    }

    private void pricing() {
        scenario("P1", "Regular Single, three March nights", "174.00",
                () -> p1(fixture("2026-03-01").hotel()).total().toString());
        scenario("P2", "Silver Double, two November nights, extra bed", "231.42",
                () -> p2(fixture("2026-11-01").hotel()).total().toString());
        scenario("P3", "Gold Suite, eight July nights, pickup and late checkout", "1702.56",
                () -> p3(fixture("2026-06-30").hotel()).total().toString());
        scenario("P4", "Ramadan Double, three February nights", "266.22", () -> {
            var hotel = fixture("2026-02-01").hotel();
            hotel.bookings().usePricing(Main.pricingPolicies().get("ramadan"));
            return create(hotel, 201, "2026-02-15", 3, REGULAR, true).total().toString();
        });
        scenario("P5", "P2 price after switching to Ramadan", "231.42", () -> {
            var hotel = fixture("2026-11-01").hotel();
            Booking booking = p2(hotel);
            hotel.bookings().usePricing(Main.pricingPolicies().get("ramadan"));
            return booking.total().toString();
        });
    }

    private void payments() {
        scenario("Y1", "Pay P1 with PayFast", "CONFIRMED", () -> {
            var hotel = fixture("2026-03-01").hotel();
            Booking booking = p1(hotel);
            hotel.bookings().pay(booking.id());
            return booking.status().name();
        });
        scenario("Y2", "Twenty-night Suite exceeds GlobalPay limit", "PENDING; declined over limit; 3784.50", () -> {
            var hotel = fixture("2026-11-01").hotel();
            Booking booking = suite20(hotel);
            String error = rejection(PaymentException.class, () -> hotel.bookings().pay(booking.id()));
            return booking.status() + "; " + (error.contains("over") ? "declined over limit" : error)
                    + "; " + booking.total();
        });
        scenario("Y3", "Retry Y2 with PayFast", "CONFIRMED", () -> {
            var hotel = fixture("2026-11-01").hotel();
            Booking booking = suite20(hotel);
            rejection(PaymentException.class, () -> hotel.bookings().pay(booking.id()));
            hotel.bookings().useGateway(Main.paymentGateways("USD").get("payfast"));
            hotel.bookings().pay(booking.id());
            return booking.status().name();
        });
    }

    private Booking suite20(HotelSession hotel) {
        hotel.bookings().useGateway(Main.paymentGateways("USD").get("globalpay"));
        return create(hotel, 301, "2026-11-01", 20, REGULAR, true);
    }

    private void refunds() {
        scenario("R1", "Cancel P1 nine days before arrival", "174.00", () -> refundP1("2026-03-01"));
        scenario("R2", "Cancel P1 four days before arrival", "87.00", () -> refundP1("2026-03-06"));
        scenario("R3", "Cancel P1 one day before arrival", "0.00", () -> refundP1("2026-03-09"));
        scenario("R4", "Cancel Gold P3 one day before arrival", "1702.56", () -> {
            var hotel = fixture("2026-06-30").hotel();
            return refund(hotel, p3(hotel));
        });
        scenario("R5", "Cancel pending stay", "CANCELLED; no refund", () -> {
            var hotel = fixture("2026-03-01").hotel();
            Booking booking = p1(hotel);
            hotel.history().execute(new CancelBookingCommand(hotel.bookings(), booking.id()));
            return booking.status() + (booking.refund().isEmpty() ? "; no refund" : "; unexpected refund");
        });
    }

    private String refundP1(String today) {
        var hotel = fixture(today).hotel();
        return refund(hotel, p1(hotel));
    }

    private String refund(HotelSession hotel, Booking booking) {
        hotel.bookings().pay(booking.id());
        hotel.history().execute(new CancelBookingCommand(hotel.bookings(), booking.id()));
        return booking.refund().map(value -> value.amount().toString()).orElse("0.00");
    }

    private void lifecycle() {
        scenario("L1", "Overlapping stay in room 201", "Room 201 is not available", () -> {
            var hotel = fixture("2026-03-10").hotel();
            create(hotel, 201, "2026-03-10", 3, REGULAR, true);
            return rejection(RoomNotAvailableException.class,
                    () -> create(hotel, 201, "2026-03-12", 2, REGULAR, true)).split(" for ")[0];
        });
        scenario("L2", "Adjacent stay in room 201", "PENDING", () -> {
            var hotel = fixture("2026-03-10").hotel();
            create(hotel, 201, "2026-03-10", 3, REGULAR, true);
            return create(hotel, 201, "2026-03-13", 2, REGULAR, true).status().name();
        });
        scenario("L3", "Book maintenance room 302", "Room 302 is not available for those dates (MAINTENANCE).",
                () -> rejection(RoomNotAvailableException.class,
                        () -> create(fixture("2026-03-10").hotel(), 302, "2026-03-10", 3, REGULAR, true)));
        scenario("L4", "Check into pending P1", "Cannot check in a PENDING booking.", () -> {
            var hotel = fixture("2026-03-10").hotel();
            Booking booking = p1(hotel);
            return rejection(InvalidStateTransitionException.class,
                    () -> hotel.history().execute(new CheckInCommand(hotel.bookings(), booking.id())));
        });
        scenario("L5", "Complete booking cycle and verify observers",
                "CHECKED_OUT; DIRTY; tasks=1; email=4; sms=4; audited=4", () -> {
            Fixture fixture = fixture("2026-03-10");
            Booking booking = fullFlow(fixture.hotel());
            long audited = fixture.hotel().audit().entries().stream()
                    .filter(line -> line.contains("Booking #" + booking.id() + " ")).count();
            return roomResult(fixture.hotel(), booking) + "; email=" + count(fixture.messages(), "[EMAIL]")
                    + "; sms=" + count(fixture.messages(), "[SMS]") + "; audited=" + audited;
        });
        scenario("L6", "Clean the checked-out room", "AVAILABLE; tasks=0", () -> {
            var hotel = fixture("2026-03-10").hotel();
            Booking booking = fullFlow(hotel);
            hotel.housekeeping().clean(booking.room().number());
            return booking.room().status() + "; tasks=" + hotel.housekeeping().tasks().size();
        });
        scenario("L7", "Confirmation for guest without a phone", "email=1; sms=0", () -> {
            Fixture fixture = fixture("2026-03-10");
            Booking booking = create(fixture.hotel(), 101, "2026-03-10", 3, REGULAR, false);
            fixture.messages().clear();
            fixture.hotel().bookings().pay(booking.id());
            return "email=" + count(fixture.messages(), "[EMAIL]") + "; sms=" + count(fixture.messages(), "[SMS]");
        });
        scenario("L8", "Reject ahmad.mail.com", "Invalid email address.",
                () -> rejection(HotelException.class, () -> new Email("ahmad.mail.com")));
    }

    private void undoRedo() {
        scenario("U1", "Undo checkout before cleaning", "CHECKED_IN; OCCUPIED; tasks=0", () -> {
            var hotel = fixture("2026-03-10").hotel();
            Booking booking = fullFlow(hotel);
            hotel.history().undo();
            return roomResult(hotel, booking);
        });
        scenario("U2", "Redo checkout and recreate its task", "CHECKED_OUT; DIRTY; tasks=1", () -> {
            var hotel = fixture("2026-03-10").hotel();
            Booking booking = fullFlow(hotel);
            hotel.history().undo();
            hotel.history().redo();
            return roomResult(hotel, booking);
        });
        scenario("U3", "Undo a cancellation with a paid refund",
                "174.00; Cannot undo cancellation because the refund has already been paid.", () -> {
            var hotel = fixture("2026-03-01").hotel();
            return refund(hotel, p1(hotel)) + "; " + rejection(HotelException.class, hotel.history()::undo);
        });
    }

    private String roomResult(HotelSession hotel, Booking booking) {
        long tasks = hotel.housekeeping().tasks().stream()
                .filter(task -> task.equals(new HousekeepingTask(booking.room().number(), booking.id()))).count();
        return booking.status() + "; " + booking.room().status() + "; tasks=" + tasks;
    }

    private Booking fullFlow(HotelSession hotel) {
        Booking booking = p1(hotel);
        var service = hotel.bookings();
        service.pay(booking.id());
        hotel.history().execute(new CheckInCommand(service, booking.id()));
        hotel.history().execute(new CheckOutCommand(service, booking.id()));
        return booking;
    }

    private Booking p1(HotelSession hotel) { return create(hotel, 101, "2026-03-10", 3, REGULAR, true); }
    private Booking p2(HotelSession hotel) { return create(hotel, 201, "2026-11-05", 2, SILVER, true, Extra.EXTRA_BED); }
    private Booking p3(HotelSession hotel) {
        return create(hotel, 301, "2026-07-01", 8, GOLD, true, Extra.AIRPORT_PICKUP, Extra.LATE_CHECKOUT);
    }

    private Booking create(HotelSession hotel, int number, String checkIn, int nights,
                           Membership membership, boolean phone, Extra... extras) {
        LocalDate start = LocalDate.parse(checkIn);
        var builder = new Booking.Builder().room(hotel.bookings().room(number))
                .dates(new DateRange(start, start.plusDays(nights)))
                .guest(new Guest("Ahmad", new Email("ahmad@mail.com"),
                        phone ? Optional.of("0590000000") : Optional.empty(), membership));
        Arrays.stream(extras).forEach(builder::extra);
        var command = new CreateBookingCommand(hotel.bookings(), builder);
        hotel.history().execute(command);
        return command.booking();
    }

    private long count(List<String> messages, String prefix) {
        return messages.stream().filter(message -> message.startsWith(prefix)).count();
    }

    private Fixture fixture(String date) {
        List<String> messages = new ArrayList<>();
        return new Fixture(Main.session(roomLines, Main.fixed(date), messages::add,
                Main.pricingPolicies().get("standard"), Main.paymentGateways("USD").get("payfast")), messages);
    }

    private void scenario(String id, String description, String expected, Supplier<String> operation) {
        total++;
        String actual;
        try {
            actual = operation.get();
        } catch (RuntimeException | AssertionError error) {
            actual = error.getClass().getSimpleName() + ": " + error.getMessage();
        }
        boolean matches = expected.equals(actual);
        if (matches) passed++;
        output.accept(id + " " + description + " | Expected: " + expected + " | Actual: " + actual
                + " | " + (matches ? "PASS" : "FAIL"));
    }

    private static String rejection(Class<? extends RuntimeException> type, Runnable operation) {
        try {
            operation.run();
        } catch (RuntimeException | AssertionError error) {
            if (type.isInstance(error)) return error.getMessage();
            throw error;
        }
        throw new AssertionError("Expected " + type.getSimpleName() + " but operation succeeded.");
    }

    private record Fixture(HotelSession hotel, List<String> messages) {}
}
