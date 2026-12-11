package hotelhub.ui;

import hotelhub.booking.Booking;
import hotelhub.command.*;
import hotelhub.domain.DateRange;
import hotelhub.domain.Email;
import hotelhub.domain.Guest;
import hotelhub.domain.HotelException;
import hotelhub.domain.Membership;
import hotelhub.payment.PaymentGateway;
import hotelhub.pricing.Extra;
import hotelhub.pricing.PricingPolicy;
import java.io.PrintStream;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Scanner;

final class Console {
    private final HotelSession hotel;
    private final Scanner input;
    private final PrintStream output;
    private final Map<String, PricingPolicy> pricing;
    private final Map<String, PaymentGateway> gateways;
    private final AcceptanceScenarios acceptance;

    Console(HotelSession hotel, Scanner input, PrintStream output, Map<String, PricingPolicy> pricing,
            Map<String, PaymentGateway> gateways, AcceptanceScenarios acceptance) {
        this.hotel = hotel;
        this.input = input;
        this.output = output;
        this.pricing = pricing;
        this.gateways = gateways;
        this.acceptance = acceptance;
    }

    void run() {
        try {
            while (true) {
                output.println("\nHotelHub | 1 Receptionist | 2 Housekeeping | 3 Manager | 4 Run acceptance scenarios | 0 Exit");
                switch (ask("Choose")) {
                    case "1" -> receptionist();
                    case "2" -> housekeeping();
                    case "3" -> manager();
                    case "4" -> acceptance.run();
                    case "0" -> { return; }
                    default -> output.println("Invalid menu choice.");
                }
            }
        } catch (NoSuchElementException endOfInput) {
            output.println("\nInput closed.");
        }
    }

    private void receptionist() {
        var bookings = hotel.bookings();
        var history = hotel.history();
        while (true) {
            output.println("\nReceptionist | 1 Rooms | 2 Availability | 3 Create booking | 4 Booking details");
            output.println("5 Pay | 6 Check in | 7 Check out | 8 Cancel | 9 No-show | 10 Undo | 11 Redo | 0 Back");
            try {
                switch (ask("Choose")) {
                    case "1" -> bookings.rooms().forEach(output::println);
                    case "2" -> bookings.available(dates()).forEach(output::println);
                    case "3" -> create();
                    case "4" -> bookingDetails(number("Booking ID"));
                    case "5" -> { int id = number("Booking ID"); bookings.pay(id); output.println(bookings.booking(id)); }
                    case "6" -> history.execute(new CheckInCommand(bookings, number("Booking ID")));
                    case "7" -> history.execute(new CheckOutCommand(bookings, number("Booking ID")));
                    case "8" -> {
                        int id = number("Booking ID");
                        history.execute(new CancelBookingCommand(bookings, id));
                        output.println("Refund: " + bookings.booking(id).refund().map(value -> value.amount().toString()).orElse("0.00"));
                    }
                    case "9" -> bookings.noShow(number("Booking ID"));
                    case "10" -> { history.undo(); output.println("Undo complete."); }
                    case "11" -> { history.redo(); output.println("Redo complete."); }
                    case "0" -> { return; }
                    default -> output.println("Invalid menu choice.");
                }
            } catch (HotelException | IllegalArgumentException | DateTimeParseException error) {
                output.println("Error: " + error.getMessage());
            }
        }
    }

    private void housekeeping() {
        while (true) {
            output.println("\nHousekeeping | 1 Tasks | 2 Clean room | 3 Rooms | 0 Back");
            try {
                switch (ask("Choose")) {
                    case "1" -> {
                        var tasks = hotel.housekeeping().tasks();
                        if (tasks.isEmpty()) output.println("No pending tasks.");
                        tasks.forEach(task -> output.println("Clean room " + task.roomNumber()));
                    }
                    case "2" -> { hotel.housekeeping().clean(number("Room number")); output.println("Room cleaned."); }
                    case "3" -> hotel.bookings().rooms().forEach(output::println);
                    case "0" -> { return; }
                    default -> output.println("Invalid menu choice.");
                }
            } catch (HotelException | IllegalArgumentException error) {
                output.println("Error: " + error.getMessage());
            }
        }
    }

    private void manager() {
        while (true) {
            output.println("\nManager | 1 Rooms | 2 Bookings | 3 Pricing | 4 Payment provider | 5 Monthly report | 6 Audit | 0 Back");
            try {
                switch (ask("Choose")) {
                    case "1" -> hotel.bookings().rooms().forEach(output::println);
                    case "2" -> hotel.bookings().bookings().forEach(output::println);
                    case "3" -> {
                        hotel.bookings().usePricing(Main.choice(pricing, ask("Pricing " + pricing.keySet())));
                        output.println("Pricing policy updated for new bookings.");
                    }
                    case "4" -> {
                        hotel.bookings().useGateway(Main.choice(gateways, ask("Provider " + gateways.keySet())));
                        output.println("Payment provider updated.");
                    }
                    case "5" -> report();
                    case "6" -> hotel.audit().entries().forEach(output::println);
                    case "0" -> { return; }
                    default -> output.println("Invalid menu choice.");
                }
            } catch (HotelException | IllegalArgumentException | DateTimeParseException error) {
                output.println("Error: " + error.getMessage());
            }
        }
    }

    private void create() {
        DateRange stay = dates();
        var available = hotel.bookings().available(stay);
        if (available.isEmpty()) {
            output.println("No rooms available for those dates.");
            return;
        }
        available.forEach(output::println);
        int roomNumber = number("Room number");
        Guest guest = new Guest(ask("Guest name"), new Email(ask("Email")),
                Optional.of(ask("Phone (optional)")),
                Membership.valueOf(ask("Membership REGULAR/SILVER/GOLD").toUpperCase(Locale.ROOT)));
        var builder = new Booking.Builder().guest(guest).dates(stay).room(hotel.bookings().room(roomNumber));
        for (Extra extra : Extra.values()) {
            if (yes(extra.name() + " (y/n)")) builder.extra(extra);
        }
        var command = new CreateBookingCommand(hotel.bookings(), builder.requests(ask("Special requests (optional)")));
        hotel.history().execute(command);
        output.println(command.booking());
    }

    private void bookingDetails(int id) {
        Booking booking = hotel.bookings().booking(id);
        output.println(booking);
        output.println("Email: " + booking.guest().email() + " | phone: "
                + booking.guest().phone().orElse("(none)") + " | membership: " + booking.guest().membership());
        booking.receipt().ifPresent(value -> output.println("Payment: " + value.reference() + " " + value.amount()));
        booking.refund().ifPresent(value -> output.println("Refund: " + value.amount() + " on " + value.date()));
    }

    private void report() {
        YearMonth month = YearMonth.parse(ask("Report month (YYYY-MM)"));
        var report = hotel.reports().generate(month);
        output.print(report.text());
        if (yes("Export to text file (y/n)")) {
            Path destination = Path.of(ask("Filename"));
            hotel.reports().export(report, destination);
            output.println("Saved " + destination.toAbsolutePath());
        }
    }

    private DateRange dates() {
        return new DateRange(LocalDate.parse(ask("Check-in (YYYY-MM-DD)")),
                LocalDate.parse(ask("Check-out (YYYY-MM-DD)")));
    }

    private boolean yes(String prompt) {
        String answer = ask(prompt).toLowerCase(Locale.ROOT);
        if (answer.equals("y")) return true;
        if (answer.equals("n")) return false;
        throw new HotelException("Enter y or n.");
    }

    private int number(String label) { return Integer.parseInt(ask(label)); }

    private String ask(String label) {
        output.print(label + "> ");
        return input.nextLine().strip();
    }
}
