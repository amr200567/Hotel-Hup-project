# Part B. Requirements traceability

| ID | Requirement | Implementation and pattern | Verification |
|---|---|---|---|
| ROOM-1 | Load room types and statuses from rooms.txt | RoomLoader, RoomFactory and subclasses, Factory Method | L3, config boundaries |
| GUEST-1 | Name, checked email, optional phone, membership | Guest, Email, Membership | L7–L8, guest boundaries |
| BOOK-1 | Build dated stays, extras and requests | Booking.Builder, DateRange, Builder | P1–P4, L1–L2 |
| BOOK-2 | Reject maintenance and conflicting dates | BookingService.available, DateRange.overlaps | L1–L3 |
| STATE-1 | Valid payment, check-in, check-out, cancellation and no-show | BookingState implementations, State | Y1–Y3, L4–L5, no-show boundaries |
| PRICE-1 | Charges, extras, adjustments, VAT and final rounding | PricingPolicy, PriceCalculator, Strategy and Decorator | P1–P5, precision boundaries |
| PAY-1 | Configurable providers, limits, retry and original-provider refunds | PaymentGateway, PayFastAdapter, GlobalPayAdapter | Y1–Y3, refund-provider tests |
| REF-1 | Timed refunds and GOLD exception | RefundPolicy, StandardRefund, GoldRefund | R1–R5, day boundaries |
| EVENT-1 | Booking email, optional SMS, checkout tasks and audit | EventPublisher and observers | L5–L7, U1–U2 |
| CLEAN-1 | List tasks and clean dirty rooms | HousekeepingService | L5–L6 |
| CMD-1 | Reversible receptionist operations with audit | CommandHistory and four command objects | U1–U3, history boundaries |
| REPORT-1 | Calendar occupancy, revenue and text export | ReportService | Reporting tests |
| UI-1 | Three roles and isolated acceptance runner | Console, Main, AcceptanceScenarios | Menu and automated tests |
| TECH-1 | Immutable values, decimal money, constructor wiring and in-memory storage | Money, Email, DateRange, Repository, Main | Source review and tests |
| CHANGE-1 | Implement official Day 5 request | Pending instructor input | Pending |

## Interpretation decisions

- Date reservations are half-open. Pending, confirmed, checked-in and checked-out stays reserve their scheduled dates. Cancelled and no-show stays release them. Physical room status controls arrival and cleaning separately. A currently dirty or occupied room can still be booked for unreserved dates.
- Reports count scheduled nights overlapping the month for confirmed, checked-in and checked-out bookings. Capacity includes every configured room, including maintenance rooms, as in the instructor denominator. Pending, cancelled and no-show stays contribute zero occupancy.
- For monthly revenue we assign the full total of each eligible booking to its check-in month. Successful refunds are subtracted in their processing month, including refunds for cancelled bookings excluded from the positive total. This follows the stated status filter and can produce negative revenue. The brief leaves accounting attribution open. Confirm this interpretation with the instructors before submission, especially whether an original cancelled charge should remain in historical gross receipts. Tests explicitly exercise both attribution dates.
- The brief specifies a day rule for check-in and no-show. Checkout is permitted after a successful check-in regardless of scheduled departure. The full-flow fixtures therefore use a fixed check-in date while exercising all transitions.
- Range validation enforces checkout after check-in. The brief provides no booking creation rule relative to the current date.
