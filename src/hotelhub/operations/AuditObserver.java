package hotelhub.operations;

public final class AuditObserver implements BookingObserver {
    private final AuditLog log;

    public AuditObserver(AuditLog log) { this.log = log; }
    @Override public void onEvent(BookingEvent event) { log.record(event.message()); }
}
