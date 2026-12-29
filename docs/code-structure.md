# Code structure

Where code goes. The words module, interface and seam follow the `codebase-design` skill.

## The app

```text
app/shared/src/commonMain/kotlin/app/ourhome/
├── App.kt                       # defines the navigation, and syncs while the app is open
├── AppDependencies.kt           # connects everything
├── Session.kt, Surroundings.kt  # who signed in, and what the phone gives to the app
├── SyncWhileOpen.kt             # when to sync while the app is open
├── tasks/                       # one folder for each subject; next: shopping, plants, pets
│   ├── domain/                  # what the subject is, in the words of the glossary, and the interfaces the rules need
│   ├── usecases/                # the rules, one class for each action
│   ├── infrastructure/          # RoomTaskRepository, tables and queries
│   └── screens/                 # screens, their ViewModels and the parts only they use
├── homes/                       # who lives in the home, and which day it is there
├── sync/                        # sends what was done on this phone and receives what changed in the home
│   ├── domain/                  # ChangeRepository and HomeApi (interfaces), and what goes through them
│   ├── usecases/                # SyncChanges: the order in which it happens
│   └── infrastructure/          # RoomChangeRepository, the queue, and KtorHomeApi, with the client generated from the contract
├── shared/                      # what belongs to no subject, in the same layers: IDs, dates in the database, colours, fonts and controls
└── database/                    # the phone's database, made of the tables of every subject
```

A layer only knows the ones closer to `domain/`:

```text
screens -> usecases -> domain <- infrastructure
```

`sync/` is not a subject. It is what every subject goes through, as `changes/` is in the API. `RoomChangeRepository` is the only code that writes the tables: it puts each change in the queue and applies it in one transaction, so nothing can change on the phone without being sent. A new subject adds its tables and its changes there.

```text
use case -> TaskRepository <- RoomTaskRepository -> RoomChangeRepository.make   (queue and tables, together)
SyncChanges -> ChangeRepository <- RoomChangeRepository
            -> HomeApi          <- KtorHomeApi -> the API
```

Everything the phone gives to the app, such as the clock, the connection and the log, is in `Surroundings`. The simulation controls it, except sending with the app closed, which only Android does. `Session` is who signed in, and is empty until sign-in exists.

The client is generated from `contract/openapi.yaml` during the build, in `build/`, so it is never committed or edited.

## The API

```text
contract/openapi.yaml            # what the phones and the API agreed on; code on both sides is generated from it
api/
├── cmd/api/                     # connects everything and starts the server
├── cmd/simulation/              # the same API with a new database, a home with two people and a login stand-in
├── internal/
│   ├── homes/                   # who lives in a home, with the same shape as tasks/
│   ├── tasks/                   # one folder for each subject, as in the app
│   │   ├── routine.go, completion.go   # what the subject is
│   │   ├── rejection.go         # why a change can never be applied
│   │   ├── repository.go        # interface: what the rules need to keep
│   │   ├── usecases/            # the rules, one function for each action
│   │   └── postgres/            # implements the interface, with the SQL of the subject (queries/)
│   ├── changes/                 # who may change a home, each change once, and what changed
│   │   ├── change.go            # a change that arrives, and what changed in a home
│   │   ├── repository.go        # interfaces: which changes were applied (Repository), and what changed (Reader)
│   │   ├── usecases/            # ApplyChange and GetChanges
│   │   └── postgres/            # the version of each home, and the changes it already applied
│   ├── unitofwork/              # interfaces: UnitOfWork, and the Repositories it gives
│   └── adapters/                # what serves every subject
│       ├── httpapi/             # answers the routes, checks the login, writes the logs
│       │   └── contract/        # generated from the contract
│       └── database/            # the tables (migrations/), and what joins the postgres/ of every subject: UnitOfWork, Reader
└── test/                        # requests to the whole API, with a real database
```

As in the app, a subject has everything about it in its folder: its `postgres/` is what `infrastructure/` is there, its root is what `domain/` is, and `adapters/database/` is what `database/` is. `migrations/` is shared because tables point to each other and are created in order. `UnitOfWork` and `Reader` are implemented there because they put together the `postgres/` of every subject, while their interfaces stay with the rules: `Reader` in `changes/`, and `UnitOfWork` in `unitofwork/`. `httpapi/` is shared because the contract is one file, and the login and the logs are the same for every route.

`changes/` is not a subject. It is what every subject goes through. It makes a change to a routine and the record that it was applied count together, and it tells what changed. Only `changes/` and `unitofwork/` know every subject, and no subject knows them. A new one adds a line to `Repositories` and its records to `HomeChanges`, and is connected to the database in `adapters/database/`.

`UnitOfWork` and `Repositories` are two things because they last a different time. There is one `UnitOfWork`, for as long as the API runs, and its only function, `Run`, opens a transaction. The `Repositories` exist only while that transaction is open, and all of them work in it: everything is kept, or nothing. So no repository can be reached without a transaction.

- `Repositories` has one repository for each subject, such as `Tasks()`, and nothing else. What reads or writes data belongs in the repository of its subject.
- A use case receives only the repositories it needs, and does not know there is a transaction. One that changes two subjects receives two.
- Nothing that cannot be undone happens inside `Run`, such as sending a notification. That is what events are for, as in [ADR 0004](adr/0004-events-in-postgres.md).

`ApplyChange` surrounds every use case that changes something, so checking who is asking, and applying each change once, is written in one place. Both happen while the home is held for this change, so nobody can leave it in between. See [ADR 0002](adr/0002-own-offline-sync-with-field-level-merge.md) and [ADR 0005](adr/0005-rules-apart-from-database-and-http.md).

```text
httpapi -> ApplyChange -> use case -> tasks.Repository <- postgres
           (rules)        (rules)     (interface)         (adapter)
```

Packages of different subjects have the same name, so the import says whose they are: `tasksusecases`, `changespostgres`. The linter checks it.

A new route starts in `contract/openapi.yaml` and a new query in the `postgres/` folder of its subject, with new tables in `migrations/`. `go generate ./...` then writes the code that nobody edits.

## Rules

These are written with the app's names and apply to the API too, except where they say so.

- **Code is grouped by subject, not by technical layer.** A change to shopping should stay inside `shopping/`. A new subject is a new folder with the same shape.
- **A subject is used through its use cases and its own types.** Only `database/`, `sync/infrastructure/` and `AppDependencies.kt` use what is in its `infrastructure/`. Screens never do, and neither do other subjects.
- **Dependencies point to the rules.** Screens know the use cases. Use cases know the repository interface. `infrastructure/` knows the interface too, and implements it. `AppDependencies.kt` connects them.
- **`shared/` is only for what belongs to no subject,** and it never imports one. What has an owner stays with it, even when others use it: `Person` is in `homes/`. That is also why `HomeDatabase`, which lists the tables of every subject, is not in `shared/`.
- **A folder for a layer exists only when it has something in it.**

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

## Lambdas in Kotlin

The last line of a lambda is its result, with no `return`, which is easy to miss in a longer one. So a lambda that gives back a value and has more than one line becomes a function with a name, and the lambda only calls it:

```kotlin
repository.changeTask(task.routineId, task.date) { completions -> complete(task, completions, now) }
```

Operations on lists and flows, and Compose, are the exception: there everyone expects it. Avoid `with` and `run`, which hide whose fields are being read. `this.` is left out, as usual in Kotlin.

## What is checked

`checkAll` fails when code outside `infrastructure/`, `database/` and what connects the parts imports the database, HTTP or the generated client, when a layer imports one it should not know, when `shared/` imports a subject, and when a use case does not have the shape above. Names and lambdas are checked in review.

`api/check.sh` fails when the rules import a database, HTTP, JSON or any library that is not in the list in `api/.golangci.yml`, when the code that knows HTTP imports a database, or the opposite, when a subject imports `changes/`, when a category of the contract is missing in the rules, or the opposite, and when a name used across lines has one or two letters.

## When to create an interface

Our rules do not depend on tools that are outside our control and may be replaced. Create an interface when one of these is true:

- **A rule needs something external:** a database, the network, a login provider, push, photo storage, a device feature, a bank. One implementation is reason enough.
- **Two of our own implementations are really used,** such as a feature that Android and the simulation do differently.

The interface:

- sits with the rules that need it, in `domain/` in the app, not beside the tool;
- uses the words of the glossary and promises a result, such as "everything done to a home is kept, or none of it", not "open a transaction";
- never shows a type of the tool. Its adapter translates, and is the only code that imports the tool.

Do not create one between two modules of ours that have a single implementation, for code without rules, such as screens and what connects the parts, or for basic types such as dates and IDs.

`TaskRepository` in the app, and `tasks.Repository` in the API, are the examples to follow.

This is easy to change, so it is not an ADR. When a rule gets in the way, change it here in the same pull request.
