package hotelhub.booking;

import hotelhub.domain.DateRange;
import hotelhub.domain.HotelException;
import hotelhub.domain.Membership;
import hotelhub.operations.BookingEvent;
import hotelhub.operations.BookingEvent.Action;
import hotelhub.operations.EventPublisher;
import hotelhub.operations.HousekeepingService;
import hotelhub.payment.PaymentGateway;
import hotelhub.payment.RefundPolicy;
import hotelhub.pricing.PricingPolicy;
import hotelhub.repository.Repository;
import hotelhub.room.Room;
import hotelhub.room.RoomStatus;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class BookingService {
    private final Repository<Booking> bookings;
    private final Repository<Room> rooms;
    private final EventPublisher events;
    private final HousekeepingService housekeeping;
    private final Clock clock;
    private final Map<Membership, RefundPolicy> refunds;
    private PricingPolicy pricing;
    private PaymentGateway gateway;
    private int nextId = 1;

    public BookingService(Repository<Booking> bookings, Repository<Room> rooms, EventPublisher events,
                          HousekeepingService housekeeping, Clock clock, Map<Membership, RefundPolicy> refunds,
                          PricingPolicy pricing, PaymentGateway gateway) {
        this.bookings = bookings;
        this.rooms = rooms;
        this.events = events;
        this.housekeeping = housekeeping;
        this.clock = clock;
        this.refunds = Map.copyOf(refunds);
        usePricing(pricing);
        useGateway(gateway);
    }

    public void usePricing(PricingPolicy policy) { pricing = Objects.requireNonNull(policy); }
    public void useGateway(PaymentGateway provider) { gateway = Objects.requireNonNull(provider); }
    public List<Booking> bookings() { return bookings.all(); }
    public List<Room> rooms() { return rooms.all(); }
    public Booking booking(int id) {
        return bookings.find(id).orElseThrow(() -> new HotelException("Unknown booking #" + id));
    }
    public Room room(int number) {
        return rooms.find(number).orElseThrow(() -> new HotelException("Unknown room " + number));
    }

    public List<Room> available(DateRange dates) {
        return rooms.all().stream().filter(room -> available(room, dates, 0)).toList();
    }

    private boolean available(Room room, DateRange dates, int exceptId) {
        return room.status() != RoomStatus.MAINTENANCE && bookings.all().stream().noneMatch(other ->
                other.id() != exceptId && other.room().number() == room.number()
                        && other.reservesDates() && other.dates().overlaps(dates));
    }

    private void requireAvailability(Booking booking) {
        if (room(booking.room().number()) != booking.room()) {
            throw new HotelException("Booking must use the registered room.");
        }
        if (!available(booking.room(), booking.dates(), booking.id())) {
            throw new RoomNotAvailableException("Room " + booking.room().number()
                    + " is not available for those dates (" + booking.room().status() + ").");
        }
    }

    public Booking create(Booking.Builder builder) {
        Booking booking = builder.id(nextId).build(pricing);
        requireAvailability(booking);
        nextId++;
        restoreCreate(booking);
        return booking;
    }

    public void restoreCreate(Booking booking) {
        requireState(booking, BookingState.PENDING, "restore booking");
        if (bookings.find(booking.id()).isPresent()) throw new HotelException("Booking already exists.");
        requireAvailability(booking);
        bookings.save(booking.id(), booking);
        emit(booking, Action.CREATED);
    }

    public void undoCreate(Booking booking) {
        requireState(booking, BookingState.PENDING, "undo creation");
        if (booking(booking.id()) != booking) throw new HotelException("Booking identity changed.");
        bookings.remove(booking.id());
        emit(booking, Action.CREATE_UNDONE);
    }

    public void pay(int id) {
        Booking booking = booking(id);
        transition(booking, booking.state().pay(booking, gateway), Action.PAID);
    }

    public Runnable checkIn(int id) {
        Booking booking = booking(id);
        transition(booking, booking.state().checkIn(booking, LocalDate.now(clock)), Action.CHECKED_IN);
        return () -> {
            requireState(booking, BookingState.CHECKED_IN, "undo check-in");
            booking.room().undoArrival();
            transition(booking, BookingState.CONFIRMED, Action.CHECK_IN_UNDONE);
        };
    }

    public Runnable checkOut(int id) {
        Booking booking = booking(id);
        transition(booking, booking.state().checkOut(booking), Action.CHECKED_OUT);
        return () -> {
            requireState(booking, BookingState.CHECKED_OUT, "undo check-out");
            housekeeping.undoDeparture(booking.room(), id);
            transition(booking, BookingState.CHECKED_IN, Action.CHECK_OUT_UNDONE);
        };
    }

    public Runnable cancel(int id) {
        Booking booking = booking(id);
        BookingState previous = booking.state();
        RefundPolicy policy = refunds.get(booking.guest().membership());
        transition(booking, previous.cancel(booking, LocalDate.now(clock), policy), Action.CANCELLED);
        return () -> {
            requireState(booking, BookingState.CANCELLED, "undo cancellation");
            if (booking.refund().isPresent()) {
                throw new HotelException("Cannot undo cancellation because the refund has already been paid.");
            }
            requireAvailability(booking);
            transition(booking, previous, Action.CANCEL_UNDONE);
        };
    }

    public void noShow(int id) {
        Booking booking = booking(id);
        transition(booking, booking.state().noShow(booking, LocalDate.now(clock)), Action.NO_SHOW);
    }

    private void requireState(Booking booking, BookingState expected, String action) {
        if (booking.state() != expected) {
            throw new InvalidStateTransitionException("Cannot " + action + " while booking is " + booking.status() + ".");
        }
    }

    private void transition(Booking booking, BookingState next, Action action) {
        booking.transition(next);
        emit(booking, action);
    }

    private void emit(Booking booking, Action action) {
        events.publish(new BookingEvent(booking.id(), booking.room().number(), booking.guest(), booking.status(), action));
    }
}
