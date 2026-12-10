package hotelhub.payment;

import com.thirdparty.PayFastClient;
import hotelhub.domain.Money;

public final class PayFastAdapter implements PaymentGateway {
    private final PayFastClient client;
    private final String credential;
    private final String currency;

    public PayFastAdapter(PayFastClient client, String credential, String currency) {
        this.client = client;
        this.credential = credential;
        this.currency = currency;
    }

    @Override public String charge(int bookingId, Money amount) {
        verify(client.makeTxn(credential, cents(amount), currency));
        return "PF-" + bookingId;
    }

    @Override public void refund(String reference, Money amount) {
        verify(client.reverseTxn(credential, cents(amount)));
    }

    private long cents(Money amount) {
        try {
            return amount.amount().movePointRight(2).longValueExact();
        } catch (ArithmeticException error) {
            throw new PaymentException("Amount exceeds the supported payment range.");
        }
    }

    private void verify(int result) {
        if (result == 451) throw new PaymentException("PayFast declined payment: over its transaction limit.");
        if (result != 0) throw new PaymentException("PayFast rejected the requested amount.");
    }
}
