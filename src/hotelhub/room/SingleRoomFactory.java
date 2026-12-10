package hotelhub.room;

public final class SingleRoomFactory extends RoomFactory {
    @Override public Room create(int number, RoomStatus status) {
        return new SingleRoom(number, status);
    }
}
