# HotelHub

Java 17 console booking system for Nablus Grand Hotel. Advanced Software Engineering, An-Najah National University. Instructors Dr. Moamin Abughazala and Yanal Sweseh. Team Hasan and Amr.

## Run with Java 17

From the HotelHub folder, using a JDK with both `java` and `javac` on PATH:

```sh
bash build.sh
java -cp build/classes hotelhub.ui.Main
java -cp build/classes hotelhub.ui.Main --acceptance
java -cp build/classes hotelhub.ui.RegressionTests
```

The two test entry points exit with a nonzero status on failure. The build script uses a POSIX shell. Eclipse uses the checked-in project settings.

## Open in Visual Studio Code

1. Install a JDK 17 and Microsoft's **Extension Pack for Java**.
2. Select **File → Open Folder** and open the extracted **HotelHub** folder containing `rooms.txt`, `.classpath` and `.vscode`.
3. Let the Java extension import the project. It reads the existing Eclipse classpath for the application, SDK and tests. If VS Code does not detect the JDK, run **Java: Configure Java Runtime** from the Command Palette and select JDK 17 for the project.
4. Open **Run and Debug**, select **HotelHub** and press **F5**. Use the integrated terminal for menu input. The same menu offers **HotelHub Acceptance Scenarios** and **HotelHub Regression Tests** launch configurations.

## Import into Eclipse

1. Install a JDK 17 and select it in **Preferences → Java → Installed JREs**.
2. Select **File → Import → General → Existing Projects into Workspace** and choose the HotelHub folder.
3. Run `src/hotelhub/ui/Main.java` as a Java Application. In **Run Configurations → Arguments**, set the working directory to the HotelHub project directory if needed.
4. In the menu, choose **4 Run acceptance scenarios**, or add `--acceptance` to the program arguments. To run regression tests, launch `tests/hotelhub/ui/RegressionTests.java` as a Java Application with the same working directory.

The supplied Eclipse source folders are `src`, `payment-sdk/src`, and `tests`. The legacy code has its own Main and is kept outside the Eclipse build path.

## Console

- Receptionist can list rooms and dated availability, create a booking, view its details, pay, check in, check out, cancel, mark no-show, undo and redo. Enter ISO dates in YYYY-MM-DD format.
- Housekeeping lists tasks and marks dirty rooms as cleaned.
- Manager switches pricing or payment provider, runs a calendar-month report, exports it and views audit entries.
- Menu item 4 runs isolated deterministic fixtures using the real mock SDKs. It leaves the interactive application data intact.

## Configuration

`rooms.txt` uses `TYPE;NUMBER[;STATUS]`. Types are SINGLE, DOUBLE and SUITE. Statuses are AVAILABLE, OCCUPIED, DIRTY and MAINTENANCE. The omitted status defaults to AVAILABLE. Comment lines begin with #. Blank lines are supported. Duplicate numbers and invalid rows report their line number.

`hotel.properties` selects `pricing=standard` or `ramadan`, `payment=payfast` or `globalpay` and `currency=USD`. Manager switches last for the current session. Previously quoted prices and receipt providers are fixed. Each provider is a supplied simulation. Email and SMS are simulated console messages.

## Structure and design

- `src/hotelhub` contains the domain values, rooms, booking and State, pricing, payment, operations, repositories, commands and UI. Main is the composition root.
- `legacy-hotel`, `payment-sdk` and `rooms.txt` preserve the instructor inputs. 
- `tests` contains the regression runner. The acceptance runner is part of the application.
- `docs/uml/draft`, `final` and `patterns` contain editable PlantUML and rendered SVGs.
- `docs` contains the diagnosis, traceability, justifications, verification logs, contribution and AI statements, Git workflow, checklist and discussion guide.

Room factories handle construction, a Builder validates and prices bookings, Strategies handle prices and refunds, Decorators stack extras, Adapters translate SDK calls, States govern transitions, Observers handle booking events, and Commands provide receptionist history.

## Baseline scope

The console has one in-memory session and one operator at a time. Restart clears reservations, history and audit. The role menus organize operations and carry no user authentication. Undo is restricted when funds have moved or housekeeping has acted. An OCCUPIED room loaded from configuration has no pre-existing stay assigned. Tests use deterministic clocks, and the normal console uses the computer's default zone. Java 17 terminal execution was verified. Eclipse GUI execution was unavailable.

Report assumptions are documented in Part B. The application passed all 24 acceptance scenarios and 26 regression cases.

## Repository

https://github.com/amr200567/Hotel-Hup-project

## Test Results

- Java 17 Build: SUCCESS
- Acceptance Scenarios: 24/24 passed
- Regression Tests: 26/26 passed

## Team

- Hasan
- Amr

See the contribution and AI usage statements for details.
