package hotelhub.room;

public final class SingleRoom extends Room {
    SingleRoom(int number, RoomStatus status) {
        super(number, "SINGLE", status, "50", "0");
    }
}
