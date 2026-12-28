# Code structure

Where code goes in the app. The words module, interface and seam follow the `codebase-design` skill.

```text
app/shared/src/commonMain/kotlin/app/ourhome/
├── App.kt, AppDependencies.kt   # connects everything and defines the navigation
├── tasks/                       # one folder for each subject; next: shopping, plants, pets
│   ├── Task.kt                  # what the subject is, in the words of the glossary
│   ├── TaskRepository.kt        # what the app can do with it
│   ├── screens/                 # screens, their ViewModels and the parts only they use
│   └── data/                    # tables and queries
├── database/                    # the phone's database, made of the tables of every subject
└── design/                      # colours, fonts and controls that any subject can use
```

## Rules

- **Code is grouped by subject, not by technical layer.** A change to shopping should stay inside `shopping/`. A new subject is a new folder with the same shape.
- **A subject is used through its repository and its own types.** Only the repository and `database/` use what is in `data/`. Screens never do, and neither do other subjects.
- **Dependencies go one way.** `App.kt` knows the screens, screens know the repository and `design/`, the repository knows `data/`. `design/` knows no subject.
- **A repository hides work.** It decides identifiers, times and what a double tap means, so a screen only says what the person did. If a new function would only pass a call along, it does not belong there.
- **Something moves to `design/` when a second subject needs it,** not before.

`android/` and `desktop/` hold only what differs between them. Tests go through the screens, as in [testing](testing.md), so moving code does not change them.

## When to create an interface

Our rules do not depend on tools that are outside our control and may be replaced. Create an interface when one of these is true:

- **A rule needs something external:** a database, the network, a login provider, push, photo storage, a device feature, a bank. One implementation is reason enough.
- **Two of our own implementations are really used,** such as a feature that Android and the simulation do differently.

The interface:

- sits beside the rules that need it, not beside the tool;
- uses the words of the glossary and promises a result, such as "the change and its operation are saved together", not "open a transaction";
- never shows a type of the tool. Its adapter translates, and is the only code that imports the tool.

Do not create one between two modules of ours that have a single implementation, for code without rules, such as screens and what connects the parts, or for basic types such as dates and IDs.

`TaskRepository` does not follow this yet: it uses Room directly. It changes with the sync, in issue 3, which brings the first rules that need protecting.

This is easy to change, so it is not an ADR. When a rule gets in the way, change it here in the same pull request.
