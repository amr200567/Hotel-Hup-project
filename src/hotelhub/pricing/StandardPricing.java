package hotelhub.pricing;

import hotelhub.domain.DateRange;
import hotelhub.domain.Membership;
import java.math.BigDecimal;
import java.time.Month;

public final class StandardPricing implements PricingPolicy {
    @Override public BigDecimal adjust(BigDecimal subtotal, DateRange dates, Membership membership) {
        Month month = dates.start().getMonth();
        if (month == Month.JULY || month == Month.AUGUST) {
            subtotal = subtotal.multiply(new BigDecimal("1.20"));
        }
        if (dates.nights() >= 7) subtotal = subtotal.multiply(new BigDecimal("0.90"));
        return subtotal.multiply(membership.priceFactor());
    }
}
