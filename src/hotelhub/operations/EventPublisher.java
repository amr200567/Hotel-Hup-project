package hotelhub.operations;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public final class EventPublisher {
    private final List<BookingObserver> observers = new ArrayList<>();
    private final Consumer<String> errorLog;

    public EventPublisher(Consumer<String> errorLog) { this.errorLog = errorLog; }
    public void register(BookingObserver observer) { observers.add(observer); }

    public void publish(BookingEvent event) {
        for (BookingObserver observer : List.copyOf(observers)) {
            try {
                observer.onEvent(event);
            } catch (RuntimeException error) {
                errorLog.accept("Observer " + observer.getClass().getSimpleName() + " failed for "
                        + event.message() + ": " + error.getMessage());
            }
        }
    }
}
