package hotelhub.operations;

import hotelhub.domain.HotelException;
import hotelhub.repository.Repository;
import hotelhub.room.Room;
import java.util.List;

public final class HousekeepingService {
    private final Repository<Room> rooms;
    private final Repository<HousekeepingTask> tasks;
    private final AuditLog audit;

    public HousekeepingService(Repository<Room> rooms, Repository<HousekeepingTask> tasks, AuditLog audit) {
        this.rooms = rooms;
        this.tasks = tasks;
        this.audit = audit;
    }

    public List<HousekeepingTask> tasks() { return tasks.all(); }

    public void enqueue(int room, int bookingId) {
        if (tasks.find(room).isEmpty()) tasks.save(room, new HousekeepingTask(room, bookingId));
    }

    public void clean(int number) {
        Room room = rooms.find(number).orElseThrow(() -> new HotelException("Unknown room " + number));
        if (tasks.find(number).isEmpty()) throw new HotelException("No cleaning task for room " + number);
        room.clean();
        tasks.remove(number);
        audit.record("Cleaned room " + number);
    }

    public void undoDeparture(Room room, int bookingId) {
        var task = tasks.find(room.number()).filter(value -> value.bookingId() == bookingId);
        if (task.isEmpty()) throw new HotelException("Cannot undo check-out after its cleaning task was completed.");
        room.undoDeparture();
        tasks.remove(room.number());
    }
}
