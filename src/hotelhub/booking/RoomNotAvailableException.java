package hotelhub.booking;

import hotelhub.domain.HotelException;

public final class RoomNotAvailableException extends HotelException {
    public RoomNotAvailableException(String message) { super(message); }
}
