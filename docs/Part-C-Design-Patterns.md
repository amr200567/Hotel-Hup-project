# Part C. Design patterns

## Factory Method

RoomLoader parses and validates rows while RoomFactory defines the construction method. SingleRoomFactory, DoubleRoomFactory and SuiteRoomFactory are concrete creators of products sharing Room. For example, a DOUBLE row resolves its factory and DoubleRoom initializes the nightly room charge and breakfast together. Without factories, the loader would branch on every type and know every constructor. Registration keeps the loader closed to modification at the cost of one creator per product. Supports OCP and SRP. [UML](uml/patterns/01-factory.svg)

## Builder

Booking.Builder collects required values and any extras or requests. BookingService supplies the ID and active policy, then calls build. The Builder validates the fields and freezes the booking's price and extra set. Without it, a long constructor or mutable setters would intermingle optional parameters and permit partially constructed bookings. The builder is mutable until build, which adds a separate construction object. Supports SRP and encapsulation. [UML](uml/patterns/02-builder.svg)

## Strategy

PricingPolicy changes the adjustment while its quote method owns VAT and final rounding. BookingService holds the selected StandardPricing or RamadanPricing and passes it to the builder. Separately, the membership mapping supplies StandardRefund or GoldRefund when ConfirmedState cancels. Without the interfaces, selection and formulas would share conditionals in the booking service. The main cost is explicit registration and tests for each policy. Supports OCP and DIP. [UML](uml/patterns/03-strategy.svg)

## Decorator

PriceCalculator models raw subtotal. The builder starts with Room.charges and wraps it in ExtraBed, AirportPickup or LateCheckout through Extra.wrap. The abstract ExtraDecorator delegates and adds its own charge. Without decorators, the builder would own all extra formulas or require a class for each combination. Small classes express each price rule, with an additional call per decorator and an enum registration for UI selection. Supports OCP and SRP. [UML](uml/patterns/04-decorator.svg)

## Adapter

PaymentGateway is the application target. PayFastAdapter converts Money to integral cents and interprets results. GlobalPayAdapter uses decimal amounts and catches the SDK exception. Receipt keeps the original adapter and reference for refunds. Without adapters, ConfirmedState and PendingState would be coupled to the incompatible SDK APIs. Adding two boundary classes isolates conversion and failure handling. Supports DIP and ISP. [UML](uml/patterns/05-adapter.svg)

## State

Booking keeps an active BookingState. The abstract state rejects unsupported operations. PendingState charges before returning CONFIRMED, ConfirmedState enforces the check-in/no-show dates and invokes refunds, and CheckedInState updates physical room status on checkout. Terminal state classes support reporting and reservation metadata through the superclass. Without State, each action would inspect a status and duplicate transition guards. The class count is higher, but permission rules are local and use polymorphism. Supports OCP and LSP. [UML](uml/patterns/06-state.svg)

## Observer

BookingService publishes a BookingEvent with a snapshot of the resulting status. EventPublisher sends the event to EmailObserver, SmsObserver, HousekeepingObserver and AuditObserver. Checkout creates a cleaning task. Booking stays independent of concrete listeners. Without Observer, the service would directly call every notification channel. Delivery order and error reporting need care. This simulation logs and isolates observer failures. Supports SRP and OCP. [UML](uml/patterns/07-observer.svg)

## Command

CreateBookingCommand, CheckInCommand, CheckOutCommand and CancelBookingCommand implement execute and undo. The receiver is BookingService. CommandHistory moves successful actions between two stacks and audits each operation. On checkout undo the receiver checks the original task before restoring the room and booking. Without commands, the console would track partial state or switch over action types during undo. Commands add bookkeeping and require compensation for each operation. Paid refunds act as an undo barrier, and direct payments and no-show have no command reversal. Supports SRP, OCP and ISP. [UML](uml/patterns/08-command.svg)

## SOLID review

- **SRP:** RoomLoader parses room configuration. ReportService calculates monthly totals. Each observer owns one kind of side effect.
- **OCP:** Add a room factory or a pricing strategy with registration in Main.
- **LSP:** Room subtypes provide valid charges even when their current status is maintenance. Both adapters share the charge/refund contract and normalized failure type.
- **ISP:** BookingObserver has one operation. PaymentGateway has only payment and refund. Housekeeping and reporting use distinct services.
- **DIP:** BookingService receives repository interfaces, pricing and refund abstractions, a gateway and a clock. Main assembles the implementations.
