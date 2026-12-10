package hotelhub.command;

import hotelhub.booking.Booking;
import hotelhub.booking.BookingService;

public final class CreateBookingCommand implements Command {
    private final BookingService service;
    private Booking.Builder builder;
    private Booking booking;

    public CreateBookingCommand(BookingService service, Booking.Builder builder) {
        this.service = service;
        this.builder = builder;
    }

    public Booking booking() { return booking; }

    @Override public void execute() {
        if (booking == null) {
            booking = service.create(builder);
            builder = null;
        } else {
            service.restoreCreate(booking);
        }
    }

    @Override public void undo() { service.undoCreate(booking); }
}
