# Home App

A personal app for organising a shared home: tasks, shopping, plants and pets.

- [Initial decisions](docs/initial-decisions.md)
- [Design](docs/design.md)
- [Code structure](docs/code-structure.md)
- [Testing](docs/testing.md)
- [Delivery: CI, releases and the public repository](docs/delivery.md)
- [Logs and telemetry](docs/observability.md)
- [Bank connection and expense privacy](docs/bank-connection.md) (planned)

## Running it

### The app

The app is in `app/`: `shared` has the screens and the data, `android` the Android app, and `desktop` a version for trying and simulating it on a computer.

```bash
cd app && TEST_DATABASE_URL=postgres://user:password@localhost:5432/postgres ./gradlew checkAll
```

This runs every check that a pull request needs, except the Android emulator. See [testing](docs/testing.md) for each part.

### The API

The API is in `api/`, and what it agreed with the app is in `contract/openapi.yaml`. It needs Go and a PostgreSQL server.

```bash
TEST_DATABASE_URL=postgres://user:password@localhost:5432/postgres api/check.sh
```

## Agent skills

The project uses [Matt Pocock's skills](https://github.com/mattpocock/skills), pinned to v1.3.2 in `.claude/settings.json`. If Claude Code does not offer them after you trust the folder, install them:

```bash
claude plugin marketplace add mattpocock/skills@v1.3.2 --scope project
claude plugin install mattpocock-skills@mattpocock --scope project
```
