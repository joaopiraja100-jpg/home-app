# Testing

How we know a change works. Agreed on 2026-12-27.

## Running the checks

### The app

One command runs what a pull request needs, except the Android emulator. It needs JDK 21, the Android SDK, and what the simulation uses to run the real API: Go and a PostgreSQL server where it can create a database.

```bash
cd app && TEST_DATABASE_URL=postgres://user:password@localhost:5432/postgres ./gradlew checkAll
```

| Part | Command | Result |
|---|---|---|
| Screen tests | `./gradlew :shared:jvmTest` | `shared/build/reports/tests/jvmTest` |
| Coverage | `./gradlew :shared:koverHtmlReport` | `shared/build/reports/kover/html` |
| Simulation, with `TEST_DATABASE_URL` | `./gradlew :desktop:simulate` | screenshots and logs in `desktop/build/simulation` |
| Fix formatting | `./gradlew ktlintFormat` | |
| Open the app in a window | `./gradlew :desktop:run` | |

### The API

One command runs what a pull request needs, except the search for known vulnerabilities, which CI does. It needs Go and a PostgreSQL server where it can create a database. Each run creates its own and removes it at the end.

```bash
TEST_DATABASE_URL=postgres://user:password@localhost:5432/postgres api/check.sh
```

| Part | Command, inside `api/` | Result |
|---|---|---|
| Tests | `go test ./...` | |
| Coverage of each line | `go tool cover -html=build/coverage.out` | opens in the browser |
| Generate code from the contract and the SQL | `go generate ./...` | |
| Fix formatting | `go run github.com/golangci/golangci-lint/v2/cmd/golangci-lint@v2.16.0 fmt` | |

## Where tests attach

Tests check behaviour from the outside, at two points only. Internal modules can change without breaking them.

1. **API:** tests send HTTP requests, as the app would, to the real API with a real PostgreSQL database.
2. **App:** tests perform a person's actions on the real screens and check what the screens show, with the real local database and a fake server that follows the OpenAPI contract.

Every answer the API gives in a test is also compared with the contract.

Do not add tests that call internal functions directly. If a rule has many cases, such as repeat dates, run the cases as a table through one of the two points.

## Coverage

- Measured on every pull request, separately for the API and the app. The report is kept with the run.
- The build fails when line coverage is below **80%** in either one.
- The code that decides repeat dates, reminders, permissions between homes, and sync merging needs **90%** line coverage.
- Generated code and the thin code that calls Android or Google services are left out of the count. Each exclusion is listed with its reason in `app/shared/build.gradle.kts` or `api/.testcoverage.yml`. The thin code that calls Android lives in `app/android`, which is not measured.
- Coverage shows what was never run. It does not show that a rule was checked, so never write a test only to raise the number.

## Simulation

The simulation runs the whole product without a phone: the real API, a real PostgreSQL database and two copies of the app, one for each person. See [ADR 0003](adr/0003-desktop-build-for-simulation.md).

It can:

- set the date, time and time zone, and jump forward, for example past midnight;
- take each app offline and back online;
- close and reopen an app, keeping its data;
- show which reminders and notifications each phone would have raised, and when;
- save a screenshot after each step, in Brazilian Portuguese or English;
- collect the logs of the API and both apps, and fail when a change cannot be followed from one phone to the other, or when a log has a name, a login or anything a person typed.

Reminders, notifications and the change of time zone arrive with the features that need them.

Google login, photo storage and push delivery are replaced by local stand-ins. The API reaches them through configuration, so it has no special test mode and no login bypass. `api/cmd/simulation` starts the API with the login stand-in, a new database and a home with two people.

Scenarios are kept in `app/desktop/src/main/kotlin/app/ourhome/desktop/Simulation.kt` and also run on every pull request. They start small, with the main flow of each feature.

## Every change made by Claude

Before saying that a change works, Claude:

1. runs the tests and the coverage check;
2. runs the simulation for the behaviour that changed, adding or updating a scenario when none covers it;
3. looks at the screenshots, compares them with the prototype and reads the visible text;
4. reads the logs of that run and looks for errors and personal data;
5. reports what was run, what was seen, and what could not be checked.

A bug is first reproduced in a test or scenario that fails, then fixed.

Changes that cannot affect a running app, such as documentation, skip the simulation. Say so in the report.

## What the simulation cannot show

The simulation does not run Android itself. Two other checks cover that:

- **Android emulator, on GitHub Actions:** installing and opening the app, sending with the app closed what was done offline, updating it over an older database, scheduling a reminder and showing it on the lock screen. Claude Code cloud sessions cannot run an emulator at a useful speed.
- **Real phones, before each version we install:** a reminder with the phone locked and idle, a reminder after a restart, a notification with the app closed, Google login, and taking a photo. This list is done by a person.

## What was tried in a cloud session

On 2026-12-27, a throwaway project showed that a Claude Code cloud session can:

- open a Compose desktop screen without a monitor, click a button, save the change with Room and take a screenshot;
- measure and enforce line coverage with Kover;
- run a local PostgreSQL 16 server, already installed there.

On 2026-12-28, the first ticket showed that a cloud session can also build the Android app and run Android Lint.

On the same day, an Android 14 emulator on GitHub Actions installed the app, opened it, completed a task and kept it after Android recreated the screen. The job takes about five minutes.

Two copies of the app also ran there against the real API and a local PostgreSQL 16, in about 15 seconds for all scenarios.

A cloud session starts without the Android SDK. `sdkmanager` does not work there, because it needs a host that is blocked. Download the command-line packages from `dl.google.com` and set `sdk.dir` in `app/local.properties`; Gradle then installs the platform by itself.

Two settings are needed there:

- the environment must allow `dl.google.com`, which serves the Android libraries;
- Maven Central refused some downloads for too many requests, so Gradle should look first in Google's mirror, `https://maven-central.storage-download.googleapis.com/maven2/`.
