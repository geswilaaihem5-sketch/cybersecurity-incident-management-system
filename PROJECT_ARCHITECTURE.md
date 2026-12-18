# Project Architecture

## Overview

The application has four layers. Each layer has one job.

```mermaid
flowchart TD
  ui["ui: windows, forms, tables"] --> service["service: tasks about many objects"]
  service --> repository["repository: storing and finding"]
  ui --> model["model and enums: data and rules of single objects"]
  service --> model
  repository --> model
```

| Package | Job | Classes |
|---|---|---|
| `cims.ui` | Shows data, takes input, shows error messages | 14 |
| `cims.service` | Creating, searching, deleting, statistics, saving and loading, sample data | 6 |
| `cims.repository` | Stores objects and finds them by id | 2 |
| `cims.model` | Incidents, people, assets, notes and their rules | 10 |
| `cims.enums` | Severity, category, status with its workflow | 3 |
| `cims.exceptions` | Forbidden status change, unknown id, refused deletion | 3 |
| `cims.util` | Input checks, ids, date format | 3 |

`Main` is outside these packages. It creates the repositories, the services and the window, connects them, and loads the saved data.

**The most important rule:** dependencies point downwards only. The model knows nothing about the services, and the services know nothing about the window. The logic can therefore be tested without opening a window, and the interface could be replaced without changing the rules.

### Where a rule belongs

| Question | Place | Example |
|---|---|---|
| Is this value valid? | model, with `InputValidator` | the title must not be empty |
| May this object do that? | model and enums | a closed incident cannot be reopened or changed |
| Does it concern several objects? | service | an analyst can be deleted only when all their incidents are closed |
| How is it shown? | ui | `IN_PROGRESS` appears as "In progress" |

## Model

```mermaid
classDiagram
  class Identifiable {
    <<interface>>
    +getId() String
  }
  class Person {
    <<abstract>>
    -String id
    -String fullName
    -String email
    +getRoleDescription()* String
    +updateDetails(String fullName, String email, String detail) void
  }
  class Analyst {
    -String specialisation
  }
  class Reporter {
    -String department
  }
  class Asset {
    <<abstract>>
    -String id
    -String name
    -String ipAddress
    +getCriticalityWeight()* int
    +getTypeDescription()* String
    +updateDetails(String name, String ipAddress, String detail) void
  }
  class Server {
    -String operatingSystem
  }
  class Workstation {
    -String assignedUser
  }
  class NetworkDevice {
    -String deviceType
  }
  class Incident {
    -String id
    -String title
    -String description
    -Severity severity
    -IncidentCategory category
    -IncidentStatus status
    -LocalDateTime reportedAt
    +changeStatus(IncidentStatus next) void
    +assignTo(Analyst analyst) void
    +addAffectedAsset(Asset asset) void
    +addLog(String authorName, String note) void
    +isClosed() boolean
    +calculateRiskScore() int
  }
  class InvestigationLog {
    -LocalDateTime timestamp
    -String authorName
    -String note
  }
  Identifiable <|.. Person
  Identifiable <|.. Asset
  Identifiable <|.. Incident
  Person <|-- Analyst
  Person <|-- Reporter
  Asset <|-- Server
  Asset <|-- Workstation
  Asset <|-- NetworkDevice
  Incident --> "1" Reporter : reported by
  Incident --> "0..1" Analyst : assigned to
  Incident o-- "0..*" Asset : affects
  Incident *-- "0..*" InvestigationLog : notes
```

Getters, setters and the enums are left out to keep the picture readable.

| Relationship | Kind | Why |
|---|---|---|
| `Incident` and `Reporter` or `Analyst` | association | The people exist independently of the incident. |
| `Incident` and `Asset` | aggregation | Several incidents can share an asset. |
| `Incident` and `InvestigationLog` | composition | Only the incident creates notes, and they cannot exist without it. |

### Status workflow

```mermaid
stateDiagram-v2
  [*] --> OPEN
  OPEN --> IN_PROGRESS
  IN_PROGRESS --> RESOLVED
  RESOLVED --> IN_PROGRESS : reopened
  RESOLVED --> CLOSED
  CLOSED --> [*]
```

`IncidentStatus.canTransitionTo()` contains the rule. `Incident.changeStatus()` enforces it and throws `InvalidStatusTransitionException` otherwise. The window asks the same method to decide which buttons to show.

### Risk score

`risk = severity weight × highest weight of the affected assets`

| Severity | Weight | | Asset | Weight |
|---|---|---|---|---|
| Low | 1 | | none or workstation | 1 |
| Medium | 2 | | network device | 2 |
| High | 3 | | server | 3 |
| Critical | 4 | | | |

Example: a high incident on a server scores 3 × 3 = 9 and ranks above a critical incident without assets, which scores 4 × 1 = 4. The weights are a simple model chosen for this project, not an official standard.

## Storage and services

```mermaid
classDiagram
  class Repository~T~ {
    <<interface>>
    +save(T item) void
    +findById(String id) Optional~T~
    +findAll() List~T~
    +deleteById(String id) boolean
  }
  class InMemoryRepository~T~ {
    -Map~String, T~ items
  }
  class IncidentService {
    +reportIncident(...) Incident
    +getIncident(String id) Incident
    +findIncidents(String text, Severity severity, IncidentStatus status) List~Incident~
    +deleteIncident(String id) void
  }
  class AssetService {
    +registerServer(...) Server
    +registerWorkstation(...) Workstation
    +registerNetworkDevice(...) NetworkDevice
    +deleteAsset(String id) void
  }
  class PersonService {
    +registerAnalyst(...) Analyst
    +registerReporter(...) Reporter
    +deleteAnalyst(String id) void
  }
  class ReportService {
    +countBySeverity() Map
    +countByStatus() Map
    +getHighestRisks(int limit) List~Incident~
    +createReport(LocalDateTime createdAt) String
    +exportReport(Path file) void
  }
  Repository <|.. InMemoryRepository
  IncidentService --> Repository
  AssetService --> Repository
  PersonService --> Repository
  AssetService --> IncidentService : asks before deleting
  PersonService --> IncidentService : asks before deleting
  ReportService --> IncidentService : reads
  class StorageService {
    -Path file
    +hasSavedData() boolean
    +save() void
    +load() void
  }
  StorageService --> IncidentService : saves and restores
  StorageService --> AssetService : saves and restores
  StorageService --> PersonService : saves and restores
```

The services receive a `Repository` in their constructor (dependency injection). They know only the interface and not how the objects are kept.

### Saving and loading

While the program runs, all data is in memory. `StorageService` writes it into one text file when the window is closed, and reads it at the next start.

```mermaid
flowchart LR
  start([Start]) --> exists{Data file exists?}
  exists -- no --> sample[Create sample data]
  exists -- yes --> valid{File readable?}
  valid -- yes --> window[Open window]
  valid -- no --> message[Explain the problem, stop]
  sample --> window
  window --> close[Window is closed]
  close --> save[Save all data]
```

- Objects refer to each other by id in the file, for example `INC-001.analyst=AN-001`.
- Loading uses the normal constructors and the normal status workflow, so a wrong value in the file is noticed.
- The data is first written into a temporary file. The old file is replaced only when the new one is complete.

## Interface

`MainFrame` holds four tabs: `DashboardPanel`, `IncidentPanel`, `AssetPanel` and `PeoplePanel`. All of them are refreshed when the user changes the tab. `IncidentPanel` opens `IncidentForm` and `IncidentDetailsPanel`.

Smaller classes are shared: `ReadOnlyTable`, `ChoiceBox`, `TextForm`, `FormDialog`, `DeleteDialog`, `ReportDialog` and `DisplayText`.

### From an input error to a message

```mermaid
sequenceDiagram
  actor User
  participant D as FormDialog
  participant F as IncidentForm
  participant S as IncidentService
  participant I as Incident
  User->>D: clicks OK with an empty title
  D->>F: save
  F->>S: reportIncident(...)
  S->>I: new Incident(...)
  I-->>D: IllegalArgumentException
  D->>User: "Title must not be empty"
  D->>User: shows the form again with all input
```

The interface contains no validation of its own. It shows the message of the model.

## Design decisions

| Decision | Reason | Rejected alternative |
|---|---|---|
| `Person` and `Asset` are abstract classes | Their subclasses share fields and code | Interfaces: the shared fields would be repeated |
| `Repository` is an interface | It is only a list of operations | A class: the services would depend on one kind of storage |
| Kinds of asset are subclasses | Each has its own data and weight | An enum with `if` chains: each new kind means editing old code |
| Status rules are in the enum and enforced by `Incident` | No screen can bypass them | Checks in the buttons: easily forgotten |
| A closed incident is read-only, enforced by `Incident` | It is a record of what happened | Only hiding the buttons: other code could still change it |
| Analysts and assets can be deleted only when all their incidents are closed | The work would lose the person or device it concerns; a resolved incident can be reopened | Removing the link silently: nobody would notice |
| Subclasses describe their own attribute (`getDetailName()`) | One form edits every kind | `instanceof` chains in the interface |
| Statistics are calculated when needed | They always match the data | Stored counters: they could become wrong |
| No database, but one text file | The brief makes databases optional. A text file needs no setup and can be read by people | A database: more setup for whoever runs the program |
| One service saves everything together | Incidents refer to people and assets | One file per repository: the references would cross the files |
| `Properties` text file | Loading calls the constructors, so every rule is checked | Java object serialization: skips the constructors and is a known security risk with manipulated files |
| No external libraries | The project runs with a JDK alone | JUnit and Maven: useful, but not needed at this size |

## Limitations of the design

- Data is saved when the window is closed or on request. Changes since the last save are lost if the program stops suddenly.
- The data file is not encrypted.
- The search looks at every incident one after the other. That is fine for hundreds of incidents, but a large system would need a database with an index.
- The program is made for one user. Several users at once would need shared storage and protection against conflicting changes.
- A new kind of asset needs a new subclass, a method in `AssetService`, a button in `AssetPanel` and a `case` in `StorageService.readAsset`.
