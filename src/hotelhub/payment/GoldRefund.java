package hotelhub.payment;

import hotelhub.domain.Money;

public final class GoldRefund implements RefundPolicy {
    @Override public Money calculate(Money paid, long daysBeforeArrival) { return paid; }
}
