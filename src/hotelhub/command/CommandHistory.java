package hotelhub.command;

import hotelhub.domain.HotelException;
import hotelhub.operations.AuditLog;
import java.util.ArrayDeque;
import java.util.Deque;

public final class CommandHistory {
    private final Deque<Command> undo = new ArrayDeque<>();
    private final Deque<Command> redo = new ArrayDeque<>();
    private final AuditLog audit;

    public CommandHistory(AuditLog audit) { this.audit = audit; }

    public void execute(Command command) {
        run("Execute", command, command::execute);
        undo.push(command);
        redo.clear();
    }

    public void undo() {
        Command command = next(undo, "undo");
        run("Undo", command, command::undo);
        redo.push(undo.pop());
    }

    public void redo() {
        Command command = next(redo, "redo");
        run("Redo", command, command::execute);
        undo.push(redo.pop());
    }

    private Command next(Deque<Command> stack, String action) {
        if (stack.isEmpty()) throw new HotelException("Nothing to " + action + ".");
        return stack.peek();
    }

    private void run(String action, Command command, Runnable operation) {
        String message = action + " " + command.getClass().getSimpleName();
        try {
            operation.run();
        } catch (HotelException error) {
            audit.record(message + " rejected: " + error.getMessage());
            throw error;
        }
        audit.record(message);
    }
}
