package hotelhub.room;

public final class SuiteRoom extends Room {
    SuiteRoom(int number, RoomStatus status) {
        super(number, "SUITE", status, "180", "25");
    }
}
