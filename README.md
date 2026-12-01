# Gym Class Manager

A Kotlin console application for managing gym members, classes and bookings, developed for Software Development Tools.

## Running the application

**Requirements:** JDK 21 and an internet connection for the first build. Gradle is included through the wrapper.

1. Clone the repository or extract its source ZIP.
2. Start the application:
   - **Windows:** double-click `start-app.bat`.
   - **macOS/Linux:** open a terminal in the project folder and run `bash start-app.sh`.
3. Select a numbered menu option and press Enter. Select **0** from the main menu to exit.

Alternatively, run `gradlew.bat run` on Windows or `./gradlew run` on macOS/Linux. The project can also be opened in IntelliJ IDEA as a Gradle project using JDK 21.

## Features

- Full create, read, update and delete operations for members, classes and their many-to-many bookings.
- Booking capacity checks, duplicate prevention, safe rescheduling and deletion of related bookings.
- Member/class searching, availability filtering and class occupancy and member booking reports.
- Input validation and JSON persistence. Data loads at startup and saves on exit to `data/gym-data.json`.

## Architecture

| Package | Responsibility |
| --- | --- |
| `model` | Member, class and booking entities |
| `service` | Business logic, booking relationships and reports |
| `persistence` | JSON storage and validation |
| `ui`, `utils` | Console menus and input handling |

The booking entity links members and classes by their IDs, allowing multiple bookings on either side of the relationship.

## Testing

Run `gradlew.bat check jacocoTestReport` on Windows or `./gradlew check jacocoTestReport` on macOS/Linux.

JUnit covers CRUD, invalid input, booking constraints, persistence and regression scenarios. Gradle enforces 90% instruction and 80% branch coverage. JaCoCo reports are generated in `build/reports/jacoco/test/html/`.

GitHub Actions runs the build, tests and console verification. Development follows an issue–branch–pull request–merge workflow. See [CHANGELOG.md](CHANGELOG.md) for milestones.

## Attribution

The course Notes App informed the project structure. ChatGPT assisted with design, implementation, testing and GitHub workflow execution.
