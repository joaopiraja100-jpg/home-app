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

The app is in `app/`: `shared` has the screens and the data, `android` the Android app, and `desktop` a version for trying and simulating it on a computer.

```bash
cd app && ./gradlew checkAll
```

This runs every check that a pull request needs, except the Android emulator. See [testing](docs/testing.md) for each part.

## Agent skills

The project uses [Matt Pocock's skills](https://github.com/mattpocock/skills), pinned to v1.3.2 in `.claude/settings.json`. If Claude Code does not offer them after you trust the folder, install them:

```bash
claude plugin marketplace add mattpocock/skills@v1.3.2 --scope project
claude plugin install mattpocock-skills@mattpocock --scope project
```
