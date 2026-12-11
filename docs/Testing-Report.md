# Testing report

## Execution

The original legacy demo compiled and ran with Zulu OpenJDK 17. The redesigned application and preserved SDK compiled using `javac --release 17` via `./build.sh`.

- `java -cp build/classes hotelhub.ui.Main --acceptance` exercised all 24 Appendix A cases. Result 24/24.
- `java -cp build/classes hotelhub.ui.RegressionTests` exercised 26 grouped cases with multiple assertions. Result 26/26.
- Interactive smoke script exercised invalid date recovery, booking creation, payment, check-in, check-out, undo/redo, housekeeping, manager report/export, scenario menu and a clean exit.
- Eclipse project metadata targets Java 17. Eclipse GUI execution was unavailable.

Raw logs are in Acceptance-Run.txt, Regression-Run.txt and Legacy-Run.txt. Acceptance checks compare computed results with instructor expectations, and tests isolate their repositories and clocks. SDKs are the original simulations. The regression gateway verifies fault handling and original-provider refund routing.

## Results by area

| Area | Evidence |
|---|---|
| Prices | P1 174.00, P2 231.42, P3 1702.56, P4 266.22, P5 unchanged 231.42 |
| Payment | Y1 confirmed, Y2 3784.50 declined and pending, Y3 confirmed after retry |
| Refund | R1 174.00, R2 87.00, R3 zero, R4 1702.56, R5 unpaid cancellation |
| Lifecycle | L1–L8 interval, maintenance, transition, observers, cleaning and validation |
| History | U1–U3 checkout reversal, redo and the paid-refund barrier |
| Additional risks | Provider thresholds, fault retry, refund boundaries, no-show dates, stale or failed reversals, calendar attribution, file export and collection immutability |

For Y2, the 20-night Suite subtotal is 3625.00. The long-stay factor of 0.90 and VAT yield 3784.50. GlobalPay rejects it and PayFast accepts it.

## Team Repository Verification

The complete project was built and executed from the
team GitHub repository using Java 17.

- Clean build: SUCCESS
- Acceptance scenarios: 24/24 passed
- Regression cases: 26/26 passed
- Main console: launched successfully

Total automated cases passed: 50/50.
