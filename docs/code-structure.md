# Code structure

Where code goes in the app. The words module, interface and seam follow the `codebase-design` skill.

```text
app/shared/src/commonMain/kotlin/app/ourhome/
├── App.kt, AppDependencies.kt   # connects everything and defines the navigation
├── tasks/                       # one folder for each subject; next: shopping, plants, pets
│   ├── Routine.kt, Completion.kt, Task.kt   # what the subject is, in the words of the glossary
│   ├── TaskRepository.kt        # interface: what the rules need to keep
│   ├── usecases/                # the rules, one class for each action
│   ├── screens/                 # screens, their ViewModels and the parts only they use
│   └── data/                    # RoomTaskRepository, tables and queries
├── database/                    # the phone's database, made of the tables of every subject
└── design/                      # colours, fonts and controls that any subject can use
```

## Rules

- **Code is grouped by subject, not by technical layer.** A change to shopping should stay inside `shopping/`. A new subject is a new folder with the same shape.
- **A subject is used through its use cases and its own types.** Only `database/` and `App.kt` use what is in `data/`. Screens never do, and neither do other subjects.
- **Dependencies point to the rules.** Screens know the use cases and `design/`. Use cases know the repository interface. `data/` knows the interface too, and implements it. `App.kt` connects them. `design/` knows no subject.
- **Something moves to `design/` when a second subject needs it,** not before.

```text
ViewModel -> use case -> TaskRepository <- RoomTaskRepository -> TaskDao
              (rules)     (interface)          (adapter)
```

`android/` and `desktop/` hold only what differs between them. Tests go through the screens, as in [testing](testing.md), so moving code does not change them.

## Use cases

- **One class for each action,** named after what it does: `CompleteTask`, not `CompleteTaskUseCase`.
- **Its only public function is `operator fun invoke`,** so it is called like a function: `completeTask(task)`.
- **It exists because it has a rule,** such as what a double tap means or which day it is in the home. If it would only pass a call along, the ViewModel uses the repository interface.
- **It has no interface of its own.** It is our code, with one implementation, and tests go through the screens.

## Names

Write names in full: `repository`, not `repo`; `completion`, not `c`. This applies to code and SQL. Short names are only for what everyone writes that way, such as `id`, and `ctx` and `err` in Go.

## What is checked

`checkAll` fails when code outside `data/`, `database/` and what connects the parts imports the database, and when a use case does not have the shape above. Names are checked in review.

## When to create an interface

Our rules do not depend on tools that are outside our control and may be replaced. Create an interface when one of these is true:

- **A rule needs something external:** a database, the network, a login provider, push, photo storage, a device feature, a bank. One implementation is reason enough.
- **Two of our own implementations are really used,** such as a feature that Android and the simulation do differently.

The interface:

- sits beside the rules that need it, not beside the tool;
- uses the words of the glossary and promises a result, such as "the change and its operation are saved together", not "open a transaction";
- never shows a type of the tool. Its adapter translates, and is the only code that imports the tool.

Do not create one between two modules of ours that have a single implementation, for code without rules, such as screens and what connects the parts, or for basic types such as dates and IDs.

`TaskRepository` is the example to follow.

This is easy to change, so it is not an ADR. When a rule gets in the way, change it here in the same pull request.
