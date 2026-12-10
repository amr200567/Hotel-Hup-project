package hotelhub.pricing;

import java.util.function.UnaryOperator;

public enum Extra {
    EXTRA_BED(ExtraBed::new), AIRPORT_PICKUP(AirportPickup::new), LATE_CHECKOUT(LateCheckout::new);

    private final UnaryOperator<PriceCalculator> decorator;
    Extra(UnaryOperator<PriceCalculator> decorator) { this.decorator = decorator; }
    public PriceCalculator wrap(PriceCalculator base) { return decorator.apply(base); }
}
