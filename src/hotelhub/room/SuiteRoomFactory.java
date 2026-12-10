package hotelhub.room;

public final class SuiteRoomFactory extends RoomFactory {
    @Override public Room create(int number, RoomStatus status) {
        return new SuiteRoom(number, status);
    }
}
