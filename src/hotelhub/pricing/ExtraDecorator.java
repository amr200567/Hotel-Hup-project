package hotelhub.pricing;

import hotelhub.domain.DateRange;
import java.math.BigDecimal;

public abstract class ExtraDecorator implements PriceCalculator {
    private final PriceCalculator base;

    protected ExtraDecorator(PriceCalculator base) { this.base = base; }
    protected abstract BigDecimal extra(DateRange dates);

    @Override public final BigDecimal subtotal(DateRange dates) {
        return base.subtotal(dates).add(extra(dates));
    }
}
