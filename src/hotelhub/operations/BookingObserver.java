package hotelhub.operations;

@FunctionalInterface
public interface BookingObserver {
    void onEvent(BookingEvent event);
}
