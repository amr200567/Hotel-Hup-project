package hotelhub.pricing;

import hotelhub.domain.DateRange;
import java.math.BigDecimal;

@FunctionalInterface
public interface PriceCalculator {
    BigDecimal subtotal(DateRange dates);
}
