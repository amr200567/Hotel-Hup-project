package hotelhub.pricing;

import hotelhub.domain.DateRange;
import hotelhub.domain.Membership;
import hotelhub.domain.Money;
import java.math.BigDecimal;

public interface PricingPolicy {
    BigDecimal adjust(BigDecimal subtotal, DateRange dates, Membership membership);

    default Money quote(PriceCalculator calculator, DateRange dates, Membership membership) {
        BigDecimal adjusted = adjust(calculator.subtotal(dates), dates, membership);
        return new Money(adjusted.multiply(new BigDecimal("1.16")));
    }
}
