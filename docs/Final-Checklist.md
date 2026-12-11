# Final compliance checklist

Verification includes Java 17 execution on the team repository.

| Brief reference | Classes and methods | Final UML | Evidence | Status |
|---|---|---|---|---|
| Part A, 10+ problems and five SOLID principles | Legacy HotelManager, Room, MaintenanceRoom, HotelService, HousekeepingStaff, MySqlDatabase | 02–07 show replacement design | 15 findings, 3 source-backed before/after examples, Legacy-Run.txt | COMPLETE AND VERIFIED |
| B1 rooms and C2 Factory Method | RoomLoader.load, RoomFactory.create, Room.charges | 03 | L3, P1–P4, valid and invalid configuration tests | COMPLETE AND VERIFIED |
| B1 guests | Guest and Email constructors | 02 | L7–L8 and regression guest validation | COMPLETE AND VERIFIED |
| B1 bookings and C2 Builder | Booking.Builder.build, BookingService.create and available, DateRange.overlaps | 02, 04 | L1–L3, regression date and field boundaries | COMPLETE AND VERIFIED |
| B1 lifecycle and C2 State | BookingState and subclasses, BookingService.checkIn/checkOut/noShow | 04, 05 | L4–L6, no-show and wrong-day tests | COMPLETE AND VERIFIED |
| B1 pricing and C2 Strategy/Decorator | PricingPolicy.quote, StandardPricing.adjust, RamadanPricing.adjust, ExtraDecorator.subtotal | 06 | P1–P5 and precision, order and price snapshot tests | COMPLETE AND VERIFIED |
| B1 providers and C2 Adapter | PaymentGateway.charge/refund, both adapters, Receipt.refund | 07 | Y1–Y3, limit and failure/retry tests, byte comparison of original SDK | COMPLETE AND VERIFIED |
| B1 refunds | ConfirmedState.cancel, StandardRefund.calculate, GoldRefund.calculate | 05, 07 | R1–R5, exact timing boundaries and original-provider tests | COMPLETE AND VERIFIED |
| B1 observers and housekeeping | EventPublisher.publish, BookingObserver.onEvent, HousekeepingService.clean | 08 | L5–L7, U1–U2 and observer/cleaning regressions | COMPLETE AND VERIFIED |
| B1 monthly reports | ReportService.generate and export | 10 | Leap-year, cross-month, states, zero capacity, full/partial refunds and file export tests | COMPLETE AND VERIFIED |
| Monthly accounting attribution | ReportService.generate | 10 | Documented and tested check-in-month sales and processing-month refunds | PENDING INSTRUCTOR CLARIFICATION |
| B2 first and final UML | Package views and pattern participants, editable sources | Draft, 01–11, 8 pattern views | PlantUML syntax and render checks, class inventory and visual review | COMPLETE AND VERIFIED |
| C1 OOP and SOLID | Main.session, BookingService and ReportService constructors, Money, DateRange, Email, Repository.all | 01, 02, 04, 10, 11 | Source scan, Java 17 build, clock and immutable snapshots tested | COMPLETE AND VERIFIED |
| C3 client and acceptance option | Console.run, receptionist, housekeeping, manager; AcceptanceScenarios.run | 11 | Scripted console smoke and 24/24 acceptance checks | COMPLETE AND VERIFIED |
| C4 pattern justifications | All eight pattern families | Editable pattern views | Eight prose sections with roles, flows, alternatives and trade-offs | COMPLETE AND VERIFIED |
| C5 command history | Four Commands, CommandHistory.execute/undo/redo | 09 | U1–U3, multi-level, invalid and interleaved operations, audit | COMPLETE AND VERIFIED |
| Java 17 / Eclipse | build.sh, Main, RegressionTests, .project, .classpath and JavaSE-17 prefs | 11 | Java 17 terminal build verified, Eclipse GUI unavailable | IMPLEMENTED BUT NOT VERIFIED |
| Additional automated tests | RegressionTests.main | Relevant package views | 26/26 grouped regression cases | COMPLETE AND VERIFIED |
| Submission documents | README, final design PDF, contribution and AI statements, Git workflow and study guide | PDF embeds final and pattern views | Readback and PDF page inspection | PENDING FINAL REVIEW |
| C6 teamwork and Git | Feature branches and reviewed pull requests | N/A | GitHub commit and pull request history | IMPLEMENTED |
| Discussion | See Project-Discussion-Guide.md | Use final package diagrams | Student rehearsal and instructor demo pending | MISSING |

Before submission, both students should rehearse the demo, review the final PDF and UML, and confirm their understanding of the implementation.
