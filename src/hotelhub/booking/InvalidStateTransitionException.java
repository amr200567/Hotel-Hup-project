package hotelhub.booking;

import hotelhub.domain.HotelException;

public final class InvalidStateTransitionException extends HotelException {
    public InvalidStateTransitionException(String message) { super(message); }
}
