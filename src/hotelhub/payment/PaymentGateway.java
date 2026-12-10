package hotelhub.payment;

import hotelhub.domain.Money;

public interface PaymentGateway {
    String charge(int bookingId, Money amount);
    void refund(String reference, Money amount);
}
