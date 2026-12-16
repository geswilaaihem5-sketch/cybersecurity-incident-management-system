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
| `cims.service` | Creating, searching, deleting, statistics, sample data | 5 |
| `cims.repository` | Stores objects and finds them by id | 2 |
| `cims.model` | Incidents, people, assets, notes and their rules | 10 |
| `cims.enums` | Severity, category, status with its workflow | 3 |
| `cims.exceptions` | Forbidden status change, unknown id, refused deletion | 3 |
| `cims.util` | Input checks, ids, date format | 3 |

`Main` is outside these packages. It creates the repositories, the services and the window, and connects them.

**The most important rule:** dependencies point downwards only. The model knows nothing about the services, and the services know nothing about the window. The logic can therefore be tested without opening a window, and the interface could be replaced without changing the rules.

### Where a rule belongs

| Question | Place | Example |
|---|---|---|
| Is this value valid? | model, with `InputValidator` | the title must not be empty |
| May this object do that? | model and enums | a closed incident cannot be reopened |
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
```

The services receive a `Repository` in their constructor (dependency injection). They know only the interface, so a version that stores data in a file or database could replace `InMemoryRepository` without changing them.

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
| Analysts and assets can be deleted only when all their incidents are closed | The work would lose the person or device it concerns; a resolved incident can be reopened | Removing the link silently: nobody would notice |
| Subclasses describe their own attribute (`getDetailName()`) | One form edits every kind | `instanceof` chains in the interface |
| Statistics are calculated when needed | They always match the data | Stored counters: they could become wrong |
| No database | The brief makes it optional, and the focus is on OOP | A database: more setup for whoever runs the program |
| No external libraries | The project runs with a JDK alone | JUnit and Maven: useful, but not needed at this size |

## Limitations of the design

- The data lives only as long as the program runs.
- The search looks at every incident one after the other. That is fine for hundreds of incidents, but a large system would need a database with an index.
- The program is made for one user. Several users at once would need shared storage and protection against conflicting changes.
- A new kind of asset needs a new subclass, a method in `AssetService` and a button in `AssetPanel`.
