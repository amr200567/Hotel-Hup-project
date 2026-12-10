package hotelhub.pricing;

import hotelhub.domain.DateRange;
import java.math.BigDecimal;

public final class LateCheckout extends ExtraDecorator {
    public LateCheckout(PriceCalculator base) { super(base); }

    @Override protected BigDecimal extra(DateRange dates) {
        return new BigDecimal("25");
    }
}
