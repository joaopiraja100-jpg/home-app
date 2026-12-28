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
- **An interface is created when there are two real implementations,** such as Android and the simulation. Until then, use the class directly.

`android/` and `desktop/` hold only what differs between them. Tests go through the screens, as in [testing](testing.md), so moving code does not change them.

This is easy to change, so it is not an ADR. When a rule gets in the way, change it here in the same pull request.
