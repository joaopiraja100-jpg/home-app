# Home App

A private app that two people use to run the home they share: tasks, shopping, plants and pets.

## Language

### Routines and tasks

**Routine** (pt-BR: rotina):
Something that needs doing, as registered by a person, with its schedule. It is for the home, unless it is private. It may repeat or happen only once.
_Avoid_: Recurring task, chore, habit

**Task** (pt-BR: tarefa):
One occurrence of a routine on a given day.
_Avoid_: To-do, item, instance

**Completion** (pt-BR: conclusão):
The record that a task was done, by whom and when. A task has at most one that counts.
_Avoid_: Check, log entry

**Undone** (pt-BR: desfeita):
Said of a completion that stopped counting because someone in the home took it back. It stays in the history.
_Avoid_: Deleted, removed

**Skipped** (pt-BR: pulada):
Said of a task that a person chose not to do this time, so the routine moves on. Different from "not done", which is a daily task that nobody completed by midnight.
_Avoid_: Cancelled, postponed

**Owner** (pt-BR: responsável):
The one person a routine belongs to. A routine without an owner belongs to anyone in the home.
_Avoid_: Assignee, user

**Private** (pt-BR: privada):
Said of a routine, and of its tasks, that only the person who registered it can see. Different from having an owner, which both people can see, and from the category "personal", which is only an icon and a colour.
_Avoid_: Hidden, secret, personal

**Reminder** (pt-BR: lembrete):
An alert on a person's phone about a task.
_Avoid_: Alarm, notification

### Changes

**Change** (pt-BR: mudança):
Something a person did on a phone, such as completing a task. It has its own identifier, called its key, and counts once however many times it is sent.
_Avoid_: Operation, event, command

**Sync** (pt-BR: sincronização):
Sending the changes made on this phone, in the order they were made, and then receiving what changed in the home.
_Avoid_: Refresh, upload, backup

**Rejected** (pt-BR: recusada):
Said of a change that can never be applied. It alters nothing in the home.
_Avoid_: Failed, conflict

### Plants and pets

**Archived** (pt-BR: arquivado):
Said of a plant or pet that is no longer in the home but whose profile and history are kept. Different from deleted, which is only for something registered by mistake.
_Avoid_: Inactive, removed

### People

**Home** (pt-BR: casa):
The space two people share in the app. Everything registered belongs to exactly one home.
_Avoid_: Household, family, group, account

**Member** (pt-BR: pessoa da casa):
A person who belongs to a home. A home has at most two.
_Avoid_: User, resident

**Invite** (pt-BR: convite):
A single-use code that a member sends so that someone else can join the home.
_Avoid_: Share link

### Shopping

**Shopping item** (pt-BR: item de compra):
Something the home needs to buy. An item exists once in the list, whoever added it.
_Avoid_: Product, task
