package hotelhub.payment;

import hotelhub.domain.Money;

public interface RefundPolicy {
    Money calculate(Money paid, long daysBeforeArrival);
}
