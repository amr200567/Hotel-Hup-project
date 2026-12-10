package hotelhub.payment;

import hotelhub.domain.HotelException;

public final class PaymentException extends HotelException {
    public PaymentException(String message) { super(message); }
}
