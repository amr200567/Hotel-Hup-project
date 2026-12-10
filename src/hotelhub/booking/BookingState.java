package hotelhub.booking;

import hotelhub.payment.PaymentGateway;
import hotelhub.payment.Receipt;
import hotelhub.payment.Refund;
import hotelhub.payment.RefundPolicy;
import hotelhub.domain.Money;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

abstract class BookingState {
    static final BookingState PENDING = new PendingState();
    static final BookingState CONFIRMED = new ConfirmedState();
    static final BookingState CHECKED_IN = new CheckedInState();
    static final BookingState CHECKED_OUT = new CheckedOutState();
    static final BookingState CANCELLED = new CancelledState();
    static final BookingState NO_SHOW = new NoShowState();

    private final BookingStatus status;
    private final boolean reservesDates;
    private final boolean reportable;

    BookingState(BookingStatus status, boolean reservesDates, boolean reportable) {
        this.status = status;
        this.reservesDates = reservesDates;
        this.reportable = reportable;
    }

    final BookingStatus status() { return status; }
    final boolean reservesDates() { return reservesDates; }
    final boolean reportable() { return reportable; }
    BookingState pay(Booking booking, PaymentGateway gateway) { throw invalid("pay"); }
    BookingState checkIn(Booking booking, LocalDate today) { throw invalid("check in"); }
    BookingState checkOut(Booking booking) { throw invalid("check out"); }
    BookingState cancel(Booking booking, LocalDate today, RefundPolicy policy) { throw invalid("cancel"); }
    BookingState noShow(Booking booking, LocalDate today) { throw invalid("mark no-show"); }

    private InvalidStateTransitionException invalid(String action) {
        return new InvalidStateTransitionException("Cannot " + action + " a " + status + " booking.");
    }
}

final class PendingState extends BookingState {
    PendingState() { super(BookingStatus.PENDING, true, false); }

    @Override BookingState pay(Booking booking, PaymentGateway gateway) {
        String reference = gateway.charge(booking.id(), booking.total());
        booking.recordPayment(new Receipt(gateway, reference, booking.total()));
        return CONFIRMED;
    }

    @Override BookingState cancel(Booking booking, LocalDate today, RefundPolicy policy) {
        return CANCELLED;
    }
}

final class ConfirmedState extends BookingState {
    ConfirmedState() { super(BookingStatus.CONFIRMED, true, true); }

    @Override BookingState checkIn(Booking booking, LocalDate today) {
        if (!today.equals(booking.dates().start())) {
            throw new InvalidStateTransitionException("Check-in is only permitted on " + booking.dates().start() + ".");
        }
        booking.room().occupy();
        return CHECKED_IN;
    }

    @Override BookingState cancel(Booking booking, LocalDate today, RefundPolicy policy) {
        long days = ChronoUnit.DAYS.between(today, booking.dates().start());
        Money amount = policy.calculate(booking.total(), days);
        if (amount.positive()) {
            booking.receipt().orElseThrow().refund(amount);
            booking.recordRefund(new Refund(amount, today));
        }
        return CANCELLED;
    }

    @Override BookingState noShow(Booking booking, LocalDate today) {
        if (today.isBefore(booking.dates().start())) {
            throw new InvalidStateTransitionException("No-show is permitted from the check-in date.");
        }
        return NO_SHOW;
    }
}

final class CheckedInState extends BookingState {
    CheckedInState() { super(BookingStatus.CHECKED_IN, true, true); }

    @Override BookingState checkOut(Booking booking) {
        booking.room().depart();
        return CHECKED_OUT;
    }
}

final class CheckedOutState extends BookingState {
    CheckedOutState() { super(BookingStatus.CHECKED_OUT, true, true); }
}

final class CancelledState extends BookingState {
    CancelledState() { super(BookingStatus.CANCELLED, false, false); }
}

final class NoShowState extends BookingState {
    NoShowState() { super(BookingStatus.NO_SHOW, false, false); }
}
