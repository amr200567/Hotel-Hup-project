package hotelhub.payment;

import com.thirdparty.GlobalPayGateway;
import hotelhub.domain.Money;

public final class GlobalPayAdapter implements PaymentGateway {
    private final GlobalPayGateway client;
    private final String credential;
    private final String currency;

    public GlobalPayAdapter(GlobalPayGateway client, String credential, String currency) {
        this.client = client;
        this.credential = credential;
        this.currency = currency;
    }

    @Override public String charge(int bookingId, Money amount) {
        try {
            return client.charge(credential, amount.amount(), currency, "booking-" + bookingId);
        } catch (GlobalPayGateway.GlobalPayException error) {
            String reason = amount.positive() ? "over its transaction limit." : "invalid amount.";
            throw new PaymentException("GlobalPay declined payment: " + reason);
        }
    }

    @Override public void refund(String reference, Money amount) {
        try {
            client.refund(credential, reference, amount.amount());
        } catch (GlobalPayGateway.GlobalPayException error) {
            throw new PaymentException("GlobalPay rejected the refund.");
        }
    }
}
