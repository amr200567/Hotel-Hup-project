package hotelhub.command;

import hotelhub.booking.BookingService;

public final class CheckOutCommand implements Command {
    private final BookingService service;
    private final int bookingId;
    private Runnable reversal;

    public CheckOutCommand(BookingService service, int bookingId) {
        this.service = service;
        this.bookingId = bookingId;
    }

    @Override public void execute() { reversal = service.checkOut(bookingId); }
    @Override public void undo() { reversal.run(); }
}
