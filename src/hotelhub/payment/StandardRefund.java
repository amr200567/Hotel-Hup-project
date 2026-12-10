package hotelhub.payment;

import hotelhub.domain.Money;

public final class StandardRefund implements RefundPolicy {
    @Override public Money calculate(Money paid, long daysBeforeArrival) {
        if (daysBeforeArrival >= 7) return paid;
        if (daysBeforeArrival >= 2) return paid.times("0.50");
        return Money.ZERO;
    }
}
