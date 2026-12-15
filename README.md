# Urban Wildlife Rescue Coordination System

**Module:** CM2601 Object Oriented Development (RGU)
**Student:** E. A. K. R. Edirisinghe | **RGU ID:** 2609865 | **IIT ID:** 20251248

A console-based Java application for a wildlife rescue organisation. It lets you:
- record reports of injured, trapped, displaced or abandoned animals
- calculate each incident's priority automatically
- match incidents to suitable rescue teams
- save all data to CSV files

## Requirements
- **JDK 21** (developed with Eclipse Temurin 21.0.11). A JDK is needed, not just a JRE.
- No separate Maven install is needed. The project includes the Maven Wrapper (`mvnw` / `mvnw.cmd`).
- An internet connection the first time, so Maven can download JUnit.

## How to run the application
Run these from the project's root folder (the folder that contains `pom.xml`):
- Windows: `mvnw.cmd compile exec:java`
- macOS/Linux or Git Bash: `./mvnw compile exec:java`
- Or open the folder in IntelliJ IDEA and run `wildliferescue.Main`.

The application reads and writes its files relative to the root folder, so it must be started from there.

## How to run the tests
- Windows: `mvnw.cmd test`
- macOS/Linux or Git Bash: `./mvnw test`
- Or in IntelliJ, right-click `src/test/java` and choose **Run 'All Tests'**.

There are 8 JUnit 5 test classes with 56 tests. They write only to a `testdata/` folder, never to the real data files.

## Files
| Path | Purpose |
|---|---|
| `data/teams.csv` | Rescue teams (loaded at start, saved after every change) |
| `data/incidents.csv` | Incidents (loaded at start, saved after every change) |
| `reports/rescue_report.txt` | Report of completed and pending incidents (menu option 10) |
| `logs/audit_log.txt` | Append-only log of every data-changing action |

The sample CSV files contain a few **invalid lines on purpose**: an unknown animal type, a missing location, a duplicate incident ID and an invalid team. They show that bad data is skipped and reported while the rest of the file still loads. Skipped lines are recorded in the audit log and are not written back on the next save. To get the original sample files back, run `git checkout -- data`.

## Assumptions
- Valid animal types are Bird, Mammal, Reptile and Amphibian. Each needs a matching team skill, e.g. "Bird handling".
- Priority score (0–100):
  - condition: Injured 30, Trapped 25, Abandoned 15, Displaced 10
  - immediate danger: +30
  - number of animals: 2–4 is +10, 5 or more is +20
  - location type: Road 20, Rooftop 15, Water 15, Residential 10, Park 5, Other 0
- Priority levels: Critical ≥ 70, High 50–69, Medium 30–49, Low < 30.
- A team is suitable if all of these hold:
  - it handles the animal type
  - it has the required skill and all the required equipment
  - it is not Unavailable
  - it is below its maximum number of simultaneous incidents
- Suitable teams are listed lowest workload first.
- Allowed incident status changes:
  - Pending Assignment → Assigned (only through "assign a team") or Cancelled
  - Assigned → In Progress, Pending Assignment (team withdrawn) or Cancelled
  - In Progress → Completed
- Contact numbers are 10 digits. Commas and semicolons in text are replaced with spaces when saving, so they don't break the CSV format.

## Known issue
On Windows, `mvnw.cmd` fails if the folder path contains parentheses, e.g. `CM2601 (Object Orientated Development)`. Move the project to a path without them, or use IntelliJ or Git Bash (`./mvnw`).
