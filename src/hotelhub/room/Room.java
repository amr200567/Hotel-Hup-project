package hotelhub.room;

import hotelhub.domain.DateRange;
import hotelhub.domain.HotelException;
import java.math.BigDecimal;
import java.util.Objects;

public abstract class Room {
    private final int number;
    private final String type;
    private final BigDecimal nightly;
    private final BigDecimal once;
    private RoomStatus status;

    protected Room(int number, String type, RoomStatus status, String nightly, String once) {
        if (number <= 0) throw new HotelException("Room number must be positive.");
        this.number = number;
        this.type = type;
        this.status = Objects.requireNonNull(status);
        this.nightly = new BigDecimal(nightly);
        this.once = new BigDecimal(once);
    }

    public int number() { return number; }
    public RoomStatus status() { return status; }
    public BigDecimal charges(DateRange dates) {
        return nightly.multiply(BigDecimal.valueOf(dates.nights())).add(once);
    }

    public void occupy() { change(RoomStatus.AVAILABLE, RoomStatus.OCCUPIED); }
    public void depart() { change(RoomStatus.OCCUPIED, RoomStatus.DIRTY); }
    public void clean() { change(RoomStatus.DIRTY, RoomStatus.AVAILABLE); }
    public void undoArrival() { change(RoomStatus.OCCUPIED, RoomStatus.AVAILABLE); }
    public void undoDeparture() { change(RoomStatus.DIRTY, RoomStatus.OCCUPIED); }

    private void change(RoomStatus expected, RoomStatus next) {
        if (status != expected) throw new HotelException("Room " + number + " is " + status + "; expected " + expected + ".");
        status = next;
    }

    @Override public String toString() { return number + " " + type + " " + status; }
}
