# Gym Class Manager

A Kotlin console application for managing gym members, classes and bookings, developed for Software Development Tools.

## Running the application

**Windows x64 (recommended):** Download the `windows-portable-app` artifact from the latest successful [main GitHub Actions build](https://github.com/20112153/20112153-Software-Development-Tools-App-Project/actions/workflows/gradle.yml?query=branch%3Amain). Extract the artifact and then the contained `gym-class-manager-windows-x64.zip` completely into a writable folder. Double-click `start-app.bat` inside `Gym-Class-Manager`. Java 21 is bundled; no Java installation, Gradle or internet is required to run this edition.

**From source (development):** Install JDK 21, extract the source ZIP or clone the repository, then double-click `start-app.bat` on Windows or run `bash start-app.sh` on macOS/Linux. The first Gradle build requires internet access. Alternatively, use `gradlew.bat run` or `./gradlew run`, or open the Gradle project in IntelliJ IDEA.

On first launch choose **1** for demonstration data or **2** to start empty. Select numbered menu options and press Enter. Member and class choices show names, IDs and available spaces. Use **0** to return to the previous menu, or type `:back` at an input prompt to cancel the current action. Select **0** from Home to save and exit.

Existing saved data loads automatically from `data/gym-data.json`. To start fresh, close the app and move that file to a separate backup location before reopening.

## Features

- Full create, read, update and delete operations for members, classes and their many-to-many bookings.
- Booking capacity checks, duplicate prevention, safe rescheduling and deletion of related bookings.
- Member/class searching, availability filtering and class occupancy and member booking reports.
- Input validation and JSON persistence. Data loads at startup and saves on exit to `data/gym-data.json`.

## Demonstration data

The optional fictional dataset includes 8 members, 5 classes and 15 bookings. Yoga is full (4/4), Strength Training is empty (0/6), and the other classes have available places. Search for `Rowan` to find two members. Member #8 has no bookings; member #1 has several. All sample records are editable through the normal menus.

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
