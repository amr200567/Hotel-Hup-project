package hotelhub.booking;

import hotelhub.domain.DateRange;
import hotelhub.domain.Guest;
import hotelhub.domain.HotelException;
import hotelhub.domain.Money;
import hotelhub.payment.Receipt;
import hotelhub.payment.Refund;
import hotelhub.pricing.Extra;
import hotelhub.pricing.PriceCalculator;
import hotelhub.pricing.PricingPolicy;
import hotelhub.room.Room;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

public final class Booking {
    private final int id;
    private final Guest guest;
    private final Room room;
    private final DateRange dates;
    private final Set<Extra> extras;
    private final String requests;
    private final Money total;
    private BookingState state = BookingState.PENDING;
    private Receipt receipt;
    private Refund refund;

    private Booking(Builder builder, Money total) {
        id = builder.id;
        guest = builder.guest;
        room = builder.room;
        dates = builder.dates;
        extras = Set.copyOf(builder.extras);
        requests = builder.requests;
        this.total = total;
    }

    public int id() { return id; }
    public Guest guest() { return guest; }
    public Room room() { return room; }
    public DateRange dates() { return dates; }
    public Set<Extra> extras() { return extras; }
    public String requests() { return requests; }
    public Money total() { return total; }
    public BookingStatus status() { return state.status(); }
    public boolean reservesDates() { return state.reservesDates(); }
    public boolean reportable() { return state.reportable(); }
    public Optional<Receipt> receipt() { return Optional.ofNullable(receipt); }
    public Optional<Refund> refund() { return Optional.ofNullable(refund); }

    BookingState state() { return state; }
    void transition(BookingState next) { state = next; }
    void recordPayment(Receipt value) { receipt = value; }
    void recordRefund(Refund value) { refund = value; }

    @Override public String toString() {
        return "#" + id + " " + guest.name() + " | " + room + " | " + dates.start() + " to " + dates.end()
                + " (" + dates.nights() + " nights) | " + status() + " | " + total
                + " | extras " + extras + " | requests " + requests;
    }

    public static final class Builder {
        private int id;
        private Guest guest;
        private Room room;
        private DateRange dates;
        private final Set<Extra> extras = EnumSet.noneOf(Extra.class);
        private String requests = "";

        Builder id(int value) { id = value; return this; }
        public Builder guest(Guest value) { guest = value; return this; }
        public Builder room(Room value) { room = value; return this; }
        public Builder dates(DateRange value) { dates = value; return this; }
        public Builder extra(Extra value) { extras.add(value); return this; }
        public Builder requests(String value) { requests = value == null ? "" : value.strip(); return this; }

        Booking build(PricingPolicy policy) {
            if (id <= 0 || guest == null || room == null || dates == null) {
                throw new HotelException("Booking ID, guest, room and dates are required.");
            }
            PriceCalculator calculator = room::charges;
            for (Extra extra : extras) calculator = extra.wrap(calculator);
            return new Booking(this, policy.quote(calculator, dates, guest.membership()));
        }
    }
}
