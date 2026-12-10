package hotelhub.operations;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

public final class AuditLog {
    private final Clock clock;
    private final List<String> entries = new ArrayList<>();

    public AuditLog(Clock clock) { this.clock = clock; }

    public void record(String message) { entries.add(clock.instant() + " " + message); }
    public List<String> entries() { return List.copyOf(entries); }
}
