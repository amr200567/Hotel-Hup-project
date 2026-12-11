# Part A. Legacy diagnosis

The unchanged demo creates three reservations, rejects a fourth for the only sellable double, cancels the first, writes a report, sends promotions, and marks room 101 clean. The captured run is in Legacy-Run.txt.

| # | File/method | Problem | Principle or smell | Consequence |
|---|---|---|---|---|
| 1 | HotelManager.bookRoom | Selects rooms, prices, persists, sends emails and prints receipts | SRP, God Class | Pricing or UI changes risk unrelated behavior |
| 2 | HotelManager.bookRoom | Switch hardcodes charges by type | OCP | New room type requires editing booking logic |
| 3 | MaintenanceRoom.getPrice | A subtype throws where normal rooms return a price | LSP | Existing pricing callers need defensive type checks |
| 4 | HousekeepingStaff.bookRoom | Contract forces a throwing booking operation | ISP, LSP | HotelService clients cannot rely on booking support |
| 5 | HousekeepingStaff.generateMonthlyReport | Mandatory report and marketing methods silently do nothing | ISP | Callers receive no signal that work was skipped |
| 6 | HotelManager fields | Directly constructs MySqlDatabase and EmailSender | DIP, hidden dependencies | Tests cannot replace infrastructure |
| 7 | HotelManager.cancelBooking | Parses values from comma-delimited text | Primitive obsession | A comma in a guest name shifts fields |
| 8 | HotelManager.isBooked | Only checks room number | Missing date model | Non-overlapping stays block each other |
| 9 | HotelManager.bookRoom | Uses the system date for seasonal adjustment | Hidden clock, business bug | The purchase month determines the premium |
| 10 | Room.clean | Public writable flag | Encapsulation | Callers bypass the cleaning workflow |
| 11 | MySqlDatabase.selectAll | Returns the writable static table | Aliasing | External callers mutate shared storage |
| 12 | HotelManager.cancelBooking | Calculates a refund only for the email | Missing integration | No money is actually returned |
| 13 | HotelManager.generateMonthlyReport | Sums all rows and uses a fixed filename | Reporting bug | No month filter, occupancy or refund accounting |
| 14 | Room.price and HotelManager.bookRoom | Uses binary floating-point for money | Precision | Arithmetic may drift around rounding boundaries |
| 15 | HotelManager.bookRoom | Treats VIP membership as a name prefix | Magic string | Identity and pricing eligibility are coupled |

## Three verified redesign examples

### 1. Availability by date

Legacy, HotelManager.isBooked

```java
if (Integer.parseInt(row.split(",")[2]) == roomNumber) return true;
```

New, DateRange.overlaps

```java
return start.isBefore(other.end) && other.start.isBefore(end);
```

BookingService combines the interval with room identity and the state's reservation flag. A checkout boundary can be used by the next stay. L1 and L2 test both sides.

### 2. Injected infrastructure

Legacy, HotelManager fields

```java
private MySqlDatabase db = new MySqlDatabase();
private EmailSender email = new EmailSender();
```

New, BookingService constructor body

```java
this.bookings = bookings;
this.rooms = rooms;
this.events = events;
this.clock = clock;
```

Main owns assembly. BookingService receives repository and clock dependencies. Regression cases use a deterministic clock and a simulated gateway that can fail charges or refunds.

### 3. Pluggable room creation

Legacy, HotelManager.bookRoom

```java
switch (roomType) {
    case "SINGLE":
        break;
    case "DOUBLE":
        total = total + 10 * nights;
```

New, RoomLoader.load

```java
Room room = factory.create(number, status);
if (rooms.putIfAbsent(number, room) != null) {
    throw new HotelException("Duplicate room number " + number);
}
```

The loader selects a registered factory by configuration key. Products include their mandatory charges, and the pricing layer uses the common Room charge method. A new type requires a factory registration and a room definition. P1 through P4 cover the existing products.

## Final verification

The redesigned system was built successfully using Java 17.

- All 24 Appendix A acceptance scenarios passed.
- All 26 additional regression cases passed.
- L1 and L2 verified overlapping and adjacent booking dates.
- Pricing tests verified decimal calculations and final rounding.
- Regression tests verified deterministic date handling, payment failures,
  refund behavior, and immutable repository snapshots.
- The room loader uses registered factories without hardcoded room-type branches.

These results support the redesign examples and demonstrate improvements
over the legacy implementation.
