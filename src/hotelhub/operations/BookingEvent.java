package hotelhub.operations;

import hotelhub.booking.BookingStatus;
import hotelhub.domain.Guest;

public record BookingEvent(int bookingId, int roomNumber, Guest guest, BookingStatus status, Action action) {
    public enum Action {
        CREATED, PAID, CHECKED_IN, CHECKED_OUT, CANCELLED, NO_SHOW,
        CREATE_UNDONE, CHECK_IN_UNDONE, CHECK_OUT_UNDONE, CANCEL_UNDONE
    }

    public String message() { return "Booking #" + bookingId + " " + action + " (" + status + ")"; }
}
