package hotelhub.pricing;

import hotelhub.domain.DateRange;
import java.math.BigDecimal;

public final class ExtraBed extends ExtraDecorator {
    public ExtraBed(PriceCalculator base) { super(base); }

    @Override protected BigDecimal extra(DateRange dates) {
        return new BigDecimal("15").multiply(BigDecimal.valueOf(dates.nights()));
    }
}
