package hotelhub.domain;

import java.math.BigDecimal;

public enum Membership {
    REGULAR("1.00"), SILVER("0.95"), GOLD("0.90");

    private final BigDecimal priceFactor;
    Membership(String factor) { priceFactor = new BigDecimal(factor); }
    public BigDecimal priceFactor() { return priceFactor; }
}
