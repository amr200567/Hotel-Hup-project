package hotelhub.operations;

import java.util.function.Consumer;

public final class EmailObserver implements BookingObserver {
    private final Consumer<String> output;

    public EmailObserver(Consumer<String> output) { this.output = output; }

    @Override public void onEvent(BookingEvent event) {
        output.accept("[EMAIL] " + event.guest().email() + " " + event.message());
    }
}
