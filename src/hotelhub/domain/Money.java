package hotelhub.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public record Money(BigDecimal amount) {
    public static final Money ZERO = new Money(BigDecimal.ZERO);

    public Money {
        amount = Objects.requireNonNull(amount).setScale(2, RoundingMode.HALF_UP);
        if (amount.signum() < 0) throw new HotelException("Money cannot be negative.");
    }

    public Money times(String factor) { return new Money(amount.multiply(new BigDecimal(factor))); }
    public boolean positive() { return amount.signum() > 0; }
    @Override public String toString() { return amount.toPlainString(); }
}
