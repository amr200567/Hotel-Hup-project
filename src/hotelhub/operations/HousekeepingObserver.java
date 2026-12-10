package hotelhub.operations;

public final class HousekeepingObserver implements BookingObserver {
    private final HousekeepingService housekeeping;

    public HousekeepingObserver(HousekeepingService housekeeping) { this.housekeeping = housekeeping; }

    @Override public void onEvent(BookingEvent event) {
        if (event.action() == BookingEvent.Action.CHECKED_OUT) {
            housekeeping.enqueue(event.roomNumber(), event.bookingId());
        }
    }
}
