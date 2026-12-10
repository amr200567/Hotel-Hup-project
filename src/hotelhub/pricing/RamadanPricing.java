package hotelhub.pricing;

import hotelhub.domain.DateRange;
import hotelhub.domain.Membership;
import java.math.BigDecimal;

public final class RamadanPricing implements PricingPolicy {
    @Override public BigDecimal adjust(BigDecimal subtotal, DateRange dates, Membership membership) {
        return subtotal.multiply(new BigDecimal("0.85"));
    }
}
