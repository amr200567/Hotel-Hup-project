package hotelhub.room;

public abstract class RoomFactory {
    public abstract Room create(int number, RoomStatus status);
}
