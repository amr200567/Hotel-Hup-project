package hotelhub.payment;

import hotelhub.domain.Money;
import java.time.LocalDate;

public record Refund(Money amount, LocalDate date) {}
