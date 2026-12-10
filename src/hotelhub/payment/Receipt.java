package hotelhub.payment;

import hotelhub.domain.Money;

public record Receipt(PaymentGateway gateway, String reference, Money amount) {
    public void refund(Money value) { gateway.refund(reference, value); }
}
