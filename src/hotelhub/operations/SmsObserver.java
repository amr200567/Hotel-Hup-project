package hotelhub.operations;

import java.util.function.Consumer;

public final class SmsObserver implements BookingObserver {
    private final Consumer<String> output;

    public SmsObserver(Consumer<String> output) { this.output = output; }

    @Override public void onEvent(BookingEvent event) {
        event.guest().phone().ifPresent(phone -> output.accept("[SMS] " + phone + " " + event.message()));
    }
}
