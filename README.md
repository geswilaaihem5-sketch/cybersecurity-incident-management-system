# Cybersecurity Incident Management System

A desktop application for recording, investigating and resolving IT security incidents. It is written in Java with a Swing interface, uses no external libraries and keeps its data in memory.

Individual project for B202 Advanced Programming, GISMA University of Applied Sciences.

![Dashboard](docs/images/dashboard.png)

## What it does

- **Dashboard:** total and unresolved incidents, counts by severity and status, and the highest risks.
- **Incidents:** report, search, filter, edit and delete incidents.
- **Incident details:** change the status, assign an analyst, link affected assets and write investigation notes.
- **Assets:** manage servers, workstations and network devices.
- **People:** manage analysts and reporters.
- **Report:** save a summary as a text file.

The main rules:

- An incident follows a fixed workflow: Open → In progress → Resolved → Closed. A resolved incident can be reopened; a closed one cannot.
- The risk score is the severity weight (1 to 4) times the weight of the most critical affected asset (1 to 3), so it runs from 1 to 12.
- An analyst or asset can be deleted only when all its incidents are closed.
- Investigation notes can be added, but not changed or removed.

| Incident list | Incident details |
|---|---|
| ![Incident list](docs/images/incidents.png) | ![Incident details](docs/images/incident-details.png) |

## How to run it

You need a JDK, version 21 or newer. The project was developed with JDK 27 and is also tested with JDK 21.

### In IntelliJ IDEA

1. Open the project folder.
2. If IntelliJ asks for a JDK, choose version 21 or newer. With a JDK older than 27, also lower the language level under **File > Project Structure > Project**.
3. Open `src/Main.java` and click the green triangle next to `main`.

### From the command line

Run the commands in the project folder. `java -version` and `javac -version` must both show version 21 or newer.

Windows PowerShell:

```powershell
javac -d out/app (Get-ChildItem src -Recurse -Filter *.java).FullName
java -cp out/app Main
```

macOS or Linux:

```bash
javac -d out/app $(find src -name "*.java")
java -cp out/app Main
```

The program starts with invented sample data: 6 incidents, 4 assets, 2 analysts and 2 reporters.

## A short tour

1. On the **Incidents** tab, select `INC-002` and click **Details...**.
2. Assign an analyst and click **Change to In progress**.
3. Write a note and click **Close**.
4. On the **People** tab, try to delete that analyst. The program refuses and tells you why.
5. On the **Dashboard**, click **Save report...**.

## Project structure

```
src/
├── Main.java          starts the application
└── cims/
    ├── enums/         severity, category, status and its workflow
    ├── exceptions/    three exceptions for broken rules
    ├── model/         incidents, people, assets, investigation notes
    ├── repository/    storage in memory behind an interface
    ├── service/       business logic, statistics, sample data
    ├── ui/            Swing windows, forms and tables
    └── util/          input checks, ids, date format
test/                  18 test classes, run with plain Java
docs/images/           screenshots
```

The interface calls the services, the services use the repositories, and the model contains the rules about single objects. See [PROJECT_ARCHITECTURE.md](PROJECT_ARCHITECTURE.md).

## Where to find the OOP principles

| Principle | Example |
|---|---|
| Encapsulation | `Incident`: private fields; the status changes only through `changeStatus()` |
| Inheritance | `Server`, `Workstation` and `NetworkDevice` extend `Asset`; `Analyst` and `Reporter` extend `Person` |
| Abstraction | abstract classes `Asset` and `Person`; interfaces `Repository` and `Identifiable` |
| Polymorphism | `getCriticalityWeight()` gives a different weight for each kind of asset and decides the risk score |
| Composition | an `Incident` creates and owns its `InvestigationLog` notes |
| Generics | `Repository<T extends Identifiable>` stores incidents, people and assets |

## Tests

18 test classes with 387 checks. They need no test library: each one is a normal class with a `main` method. In IntelliJ, open a class under `test/` and click the green triangle. For the command line and the results, see [TESTING_DOCUMENTATION.md](TESTING_DOCUMENTATION.md).

## Known limitations

- All data is lost when the program ends. Only the report can be saved.
- There is no login and there are no user rights.
- The program is made for one user on one computer.
- Closed incidents can still be edited.
- The report is plain text and always covers all incidents.

## Documents

| File | Content |
|---|---|
| [PROJECT_ARCHITECTURE.md](PROJECT_ARCHITECTURE.md) | Layers, class diagrams, design decisions |
| [TESTING_DOCUMENTATION.md](TESTING_DOCUMENTATION.md) | Test approach, results, problems found |
