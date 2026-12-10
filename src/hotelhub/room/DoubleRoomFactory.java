package hotelhub.room;

public final class DoubleRoomFactory extends RoomFactory {
    @Override public Room create(int number, RoomStatus status) {
        return new DoubleRoom(number, status);
    }
}
