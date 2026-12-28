# Code structure

Where code goes. The words module, interface and seam follow the `codebase-design` skill.

## The app

```text
app/shared/src/commonMain/kotlin/app/ourhome/
├── App.kt                       # defines the navigation, and syncs while the app is open
├── AppDependencies.kt           # connects everything
├── tasks/                       # one folder for each subject; next: shopping, plants, pets
│   ├── Routine.kt, Completion.kt, Task.kt   # what the subject is, in the words of the glossary
│   ├── TaskChange.kt            # what a person can do to it, each with its key
│   ├── TaskRepository.kt        # interface: what the rules need to keep
│   ├── usecases/                # the rules, one class for each action
│   ├── screens/                 # screens, their ViewModels and the parts only they use
│   └── data/                    # RoomTaskRepository, tables and queries
├── homes/                       # who lives in the home
├── changes/                     # sends what was done on this phone and receives what changed in the home
│   ├── Synchroniser.kt, SyncWhileOpen.kt    # the order in which it happens, and when
│   ├── HomeApi.kt, PhoneCopy.kt # interfaces: the home as both phones share it, and as this phone keeps it
│   ├── data/                    # RoomPhoneCopy and the queue
│   └── network/                 # KtorHomeApi, with the client generated from the contract
├── database/                    # the phone's database, made of the tables of every subject
└── design/                      # colours, fonts and controls that any subject can use
```

`changes/` is not a subject. It is what every subject goes through, as in the API. `RoomPhoneCopy` is the only code that writes the tables: it puts each change in the queue and applies it in one transaction, so nothing can change on the phone without being sent. A new subject adds its tables and its changes there.

```text
use case -> TaskRepository <- RoomTaskRepository -> RoomPhoneCopy.make   (queue and tables, together)
Synchroniser -> PhoneCopy <- RoomPhoneCopy
             -> HomeApi   <- KtorHomeApi -> the API
```

Everything the phone gives to the app, such as the clock, the connection and the log, is in `Surroundings`. The simulation controls all of it. `Session` is who signed in, and is empty until sign-in exists.

The client is generated from `contract/openapi.yaml` during the build, in `build/`, so it is never committed or edited.

## The API

```text
contract/openapi.yaml            # what the phones and the API agreed on; code on both sides is generated from it
api/
├── cmd/api/                     # connects everything and starts the server
├── internal/
│   ├── tasks/                   # one folder for each subject, as in the app
│   │   ├── routine.go, completion.go   # what the subject is
│   │   ├── rejection.go         # why a change can never be applied
│   │   ├── repository.go        # interface: what the rules need to keep
│   │   ├── usecases/            # the rules, one function for each action
│   │   └── postgres/            # implements the interface, with the SQL of the subject (queries/)
│   ├── changes/                 # who may change a home, each change once, and what changed
│   │   ├── change.go, changed.go
│   │   ├── repository.go        # interfaces: every home, and one home while it is being changed
│   │   └── postgres/            # implements the interfaces, and opens the transaction
│   └── adapters/                # what serves every subject
│       ├── httpapi/             # answers the routes, checks the login, writes the logs
│       │   └── contract/        # generated from the contract
│       └── database/            # the tables (migrations/), made of the ones of every subject
└── test/                        # requests to the whole API, with a real database
```

As in the app, a subject has everything about it in its folder: its `postgres/` is what `data/` is there, and `adapters/database/` is what `database/` is. `migrations/` is shared because tables point to each other and are created in order. `httpapi/` is shared because the contract is one file, and the login and the logs are the same for every route.

`changes/` is not a subject. It is what every subject goes through, and the only one of the rules that knows them all. It opens the transaction, so that a change to a routine and the record that it was applied are saved together, and it gathers what changed. A new subject adds a few lines there.

`changes.Apply` surrounds every use case that changes something, so checking who is asking, and applying each change once, is written in one place. Both happen while the home is held for this change, so nobody can leave it in between. See [ADR 0002](adr/0002-own-offline-sync-with-field-level-merge.md) and [ADR 0005](adr/0005-rules-apart-from-database-and-http.md).

```text
httpapi -> changes.Apply -> use case -> tasks.Repository <- postgres
           (rules)          (rules)     (interface)         (adapter)
```

A new route starts in `contract/openapi.yaml` and a new query in the `postgres/` folder of its subject, with new tables in `migrations/`. `go generate ./...` then writes the code that nobody edits.

## Rules

These are written with the app's names and apply to the API too, except where they say so.

- **Code is grouped by subject, not by technical layer.** A change to shopping should stay inside `shopping/`. A new subject is a new folder with the same shape.
- **A subject is used through its use cases and its own types.** Only `database/`, `changes/data/` and `AppDependencies.kt` use what is in `data/`. Screens never do, and neither do other subjects.
- **Dependencies point to the rules.** Screens know the use cases and `design/`. Use cases know the repository interface. `data/` knows the interface too, and implements it. `AppDependencies.kt` connects them. `design/` knows no subject.
- **Something moves to `design/` when a second subject needs it,** not before.

```text
ViewModel -> use case -> TaskRepository <- RoomTaskRepository -> TaskDao
              (rules)     (interface)          (adapter)
```

`android/` and `desktop/` hold only what differs between them. Tests go through the screens, as in [testing](testing.md), so moving code does not change them.

## Use cases

In the app:

- **One class for each action,** named after what it does: `CompleteTask`, not `CompleteTaskUseCase`.
- **Its only public function is `operator fun invoke`,** so it is called like a function: `completeTask(task)`.
- **It exists because it has a rule,** such as what a double tap means or which day it is in the home. If it would only pass a call along, the ViewModel uses the repository interface.
- **It has no interface of its own.** It is our code, with one implementation, and tests go through the screens.

In the API it is one function for each action, such as `usecases.CompleteTask`. Every change has one, even when it only saves, so that the route never talks to the repository.

## Names

Write names in full: `repository`, not `repo`; `completion`, not `c`. This applies to code and SQL. Short names are only for what everyone writes that way, such as `id`, and `ctx` and `err` in Go.

## What is checked

`checkAll` fails when code outside `data/`, `network/`, `database/` and what connects the parts imports the database, HTTP or the generated client, and when a use case does not have the shape above. Names are checked in review.

`api/check.sh` fails when the rules import a database, HTTP, JSON or any library that is not in the list in `api/.golangci.yml`, when the code that knows HTTP imports a database, or the opposite, and when a name used across lines has one or two letters.

## When to create an interface

Our rules do not depend on tools that are outside our control and may be replaced. Create an interface when one of these is true:

- **A rule needs something external:** a database, the network, a login provider, push, photo storage, a device feature, a bank. One implementation is reason enough.
- **Two of our own implementations are really used,** such as a feature that Android and the simulation do differently.

The interface:

- sits beside the rules that need it, not beside the tool;
- uses the words of the glossary and promises a result, such as "everything done to a home is kept, or none of it", not "open a transaction";
- never shows a type of the tool. Its adapter translates, and is the only code that imports the tool.

Do not create one between two modules of ours that have a single implementation, for code without rules, such as screens and what connects the parts, or for basic types such as dates and IDs.

`TaskRepository` in the app, and `changes.Homes` in the API, are the examples to follow.

This is easy to change, so it is not an ADR. When a rule gets in the way, change it here in the same pull request.
