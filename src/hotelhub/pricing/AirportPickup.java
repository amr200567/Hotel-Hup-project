package hotelhub.pricing;

import hotelhub.domain.DateRange;
import java.math.BigDecimal;

public final class AirportPickup extends ExtraDecorator {
    public AirportPickup(PriceCalculator base) { super(base); }

    @Override protected BigDecimal extra(DateRange dates) {
        return new BigDecimal("20");
    }
}
