# Cybersecurity Incident Management System

**Module:** B202 Advanced Programming, GISMA University of Applied Sciences

**Name:** Aihem Geswila

**Student ID:** GH1043158

**Repository:** https://github.com/geswilaaihem5-sketch/cybersecurity-incident-management-system

**Video:** [link to your video]

## 1. Introduction

All organisations with computer systems have experienced some sort of security incident where an employee clicked on a phoney login link, there was a virus discovered in a laptop, or a database has suddenly become accessible via the internet. Dealing with one incident is not usually the difficult part; rather, it is keeping track of them all. Which are still ongoing? Which one is most critical at the moment?

My system is a desktop-based application that provides solutions to those questions to a security team. The users will be able to enter information about an incident, categorize it according to severity level and category, assign an analyst to it, relate it to the IT assets involved, add notes from the investigation, and process the incident along the fixed lifecycle until its completion. The dashboard will display statistics related to incidents currently open and the highest risks. Summary will also be available for saving as a text file. Information will be saved on closing the application and will be loaded back on starting the application (Shaked et al., 2023).

It is a management tool and nothing more. It does not detect attacks or replace a monitoring system. It records what people report and helps them work through it in an orderly way.

The specification calls for an application written in Java which will show the use of Object-Oriented Programming. The choice of language was Java, Swing GUI and no third-party library, so that the application works on every machine with JDK installed without any installation process. No database was required as well since, in accordance with the specification, it is optional, and one text file is sufficient for the single user. I need a program of such a size that I am able to describe it in full.

## 2. System Architecture

### 2.1 Layers

The application has 42 source files in seven packages. They form four layers, and each layer has one job.

| **Layer** | **Package** | **Job** |
|---|---|---|
| Interface | `cims.ui` | Shows data, takes input, shows messages |
| Service | `cims.service` | Tasks that concern many objects: searching, deleting, statistics, saving |
| Storage | `cims.repository` | Stores objects and finds them by id |
| Model | `cims.model`, `cims.enums` | The data and the rules of single objects |

This is a single principle that stands out above the rest: Dependencies only go down. The model does not have any knowledge of the services, and the services do not have any knowledge of the window. There were two advantages to this approach. Firstly, the logic was tested without ever using the window. Secondly, each principle has its home, with a principle about a single event being placed in Incident, and a principle about multiple events being placed in a service.

![Figure 1](docs/images/class-diagram.png)

*Figure 1: UML class diagram of the incident management model*

### 2.2 Object-oriented principles

**Encapsulation.** The statuses for all fields are private. There is no way to set status on incident's status since there is no setter for status. The status can be set only using changeStatus() method, which performs a workflow check first.

**Inheritance and abstraction.** `Server`, `Workstation` and `NetworkDevice` extend the abstract class `Asset`, and `Analyst` and `Reporter` extend the abstract class `Person`. The parent classes are abstract because "an asset" or "a person" alone is never created. They hold the shared fields and checks, so these are written only once.

**Polymorphism.** Each kind of asset returns its own criticality weight: 3 for a server, 2 for a network device and 1 for a workstation. The risk score of an incident is its severity weight multiplied by the highest weight of its affected assets. `Incident` only calls `getCriticalityWeight()` and never asks which kind of asset it has. A new kind of asset does not change the risk calculation.

**Interfaces and generics.** `Repository<T extends Identifiable>` describes what every storage can do. One generic class, `InMemoryRepository<T>`, stores incidents, assets, analysts and reporters. The compiler prevents a server from being stored among the incidents.

**Relationships between objects.** An incident refers to its reporter and analyst (association), shares assets with other incidents (aggregation) and owns its investigation notes (composition). Only `Incident` can create a note, because the constructor of `InvestigationLog` is not public.

**Dependency injection.** The services do not create their own storage. Repositories are created by Main and passed to the services using their constructors. The service thus depends solely on the Repository interface, and every test can begin with its own empty storage. This is how the concept of decoupling components in terms of dependencies is followed (Laigner et al., 2022).

**Exceptions.** Three small exception classes describe the three ways a request can fail for a reason that is not bad input: a forbidden status change, an unknown id and a refused deletion. For invalid values the program uses Java's own `IllegalArgumentException`. A separate validation exception was planned at first and then dropped, because it would have said the same thing with one more class.

### 2.3 Design decisions

Three decisions shaped the design, and each has a cost.

Classes of assets are subclasses, not a single class with a type member. The other option, which is an enum with conditionals, will require modification of existing code each time a new class is added. The disadvantage is that a new kind still needs a method in `AssetService`, a button in the window and one line in the storage code, so the design is not fully "closed".

The workflow is written once, in the enum `IncidentStatus`, and enforced by `Incident`. The window asks the same method which buttons to show. The alternative, checks inside button handlers, would be easy to forget on one screen.

Statistics are calculated as and when required and are not stored anywhere. Storing counters will give us increased speed, but there is a possibility of counters going wrong. With such little data to deal with, accuracy was more important than speed for me.

## 3. Implementation

### 3.1 Development process

The development process consisted of seventeen phases in the following order: enums and models first, followed by storage, services, and only then, the window. At each phase, there were three activities in the sequence: compile, test, and document. And a phase wasn't completed until all tests from previous phases were passed.

The order was planned like that because the interface wasn't created until after the model and services had been implemented and thoroughly tested, which made the interface as thin as possible. If a window displayed any problem, the cause of the error could be found in the window itself.

My design decisions for this project have been using Java Swing without any external libraries, text files for storage, and model-based validation. The documented validations include the invalid inputs, incidents state change, and deletion conditions. I will be tracing these validations from the source code, performing independent validations and explaining my decisions to my lecturer.

### 3.2 The status workflow

An incident moves from Open to In progress, to Resolved and to Closed. A resolved incident can be reopened; a closed one cannot.

```java
public boolean canTransitionTo(IncidentStatus next) {
    return switch (this) {
        case OPEN -> next == IN_PROGRESS;
        case IN_PROGRESS -> next == RESOLVED;
        case RESOLVED -> next == CLOSED || next == IN_PROGRESS;
        case CLOSED -> false;
    };
}
```

There is no default case for this switch. Should a fifth case be added to the switch, the compiler will reject the program until that rule is added. I like this aspect of it because the compiler catches the error, not the programmer.

### 3.3 Validation in the model

Each constructor performs validation of its arguments using only one common class InputValidator. There is no such thing as a blank Incident with an empty title. The interface does not perform any validation at all; it simply catches the thrown exception. This means the same rule applies whether an incident is created through the window, by the sample data or by loading a file.

Changes to several fields use one method, `updateDetails()`, which checks all values first and changes them afterwards. If one value is invalid, the object stays completely unchanged.

### 3.4 Searching and counting

The incidents list can be searched for by text and filtered by severity and status. This is done by IncidentService.findIncidents using one stream and three filters, where an empty value signifies "do not filter by this". The search looks for text matches ignoring case, thus DATABASE matches "Open database port".

Ids such as `INC-007` are created by a small class, `IdGenerator`. An early version raised its number as soon as an id was requested, so an invalid input used up a number and left a gap. Now the services confirm an id only after the object has been stored. Numbers of deleted objects are never given out again, because an old report could otherwise point to a different incident.

### 3.5 Closed incidents

A closed incident is a record of what happened, so it must not change afterwards. Every method of `Incident` that changes data first calls a private method, `requireNotClosed()`, which throws an `IllegalStateException` if the incident is closed. The window additionally hides the input fields of a closed incident, but only for the user's comfort. If the rule existed only in the window, other code, such as a future import function, could still change the incident.

### 3.6 Saving the data

Until stage 15 all data was lost when the program ended. Stage 16 added `StorageService`, which writes all objects into one text file using Java's `Properties` class. An object reference is written as an id, for example `INC-001.analyst=AN-001`.

Java’s default serialization mechanism has been avoided because it generates objects without invoking constructors, thus potentially leading to invalid data in the files without any recognition of this fact and poses security issues due to reading of manipulated serialized data (Bloch, 2018). This was not desirable for a cybersecurity project. Therefore, the loading invokes constructors as well and the incident gets into the desired state after being loaded via the standard workflow procedure. There is no way of bypassing the protocol.

Two particular features of saving contribute to its safety. The data is first written to the temporary file, and the old file is substituted only after the new one is finished. Otherwise, in case of corruption of the file, an error message will be displayed and the program won’t launch, as this might lead to overwriting of user’s file while launching the application with sample data and saving on exit.

### 3.7 The interface

The window has four tabs: dashboard, incidents, assets and people. Small reusable classes keep the screens short: one table class, one generic choice box and one dialog that keeps a form open until the input is valid. Thanks to the methods `getDetailName()` and `getDetail()`, one form edits every kind of asset and person without `instanceof` checks.

## 4. Results

The finished application covers all planned functions. The first start shows invented sample data with six incidents, four assets, two analysts and two reporters.

![Figure 2](docs/images/dashboard.png)

*Figure 2: dashboard with the key numbers and the highest risks*

![Figure 3](docs/images/incidents.png)

*Figure 3: incident list with search and filters*

![Figure 4](docs/images/incident-details.png)

*Figure 4: incident details with status, analyst, assets and notes*

![Figure 5](docs/images/deletion-refused.png)

*Figure 5: deletion refused for an analyst with non-closed incidents (Swing render of the actual exception)*

![Figure 6](docs/images/closed-incident.png)

*Figure 6: closed incident displayed without editing controls (Swing component render)*

### 4.1 Testing

The project contains 19 test classes that have 460 assertions. They all work with both Java 27 and Java 21. It is worth saying that it is an ordinary class that has a main function, so there is no need for any external library to use it. In general, JUnit is used for such tests and makes more detailed reports.

Four kinds of testing were used:

1. Automatic tests of single classes with valid input, invalid input and special cases.
1. One test that follows an incident through all services, from the report to closing.
1. The real window, operated by a temporary program that pressed the buttons and read the results.
1. Bugs planted on purpose in a copy of the code. If the tests still passed, they were not good enough.

The fourth kind taught me the most. In stage 4 a planted bug in the risk score was not noticed, which showed that the test was too weak. After that, every new rule was tested in this way. For the read-only rule of closed incidents, each of the nine protecting lines was removed one after the other, and the tests noticed every removal. This approach is a form of mutation testing, which assesses the ability of test suites to detect deliberately introduced faults (Sánchez et al., 2022).

### 4.2 Evaluation

The rules hold in every tested case. For example, an IP address `10.0.0.300` is rejected with a clear message, a critical incident on a server gets the highest risk score of 12, and an analyst with a resolved incident cannot be deleted.

| **Case** | **Result** |
|---|---|
| Incident with an empty title | "Title must not be empty"; nothing is stored |
| Change from Open directly to Resolved | Refused with a clear message |
| Change the title of a closed incident | Refused; the incident is unchanged |
| Data file with an unknown severity | The reason is shown; nothing is loaded and the file is not changed |

Similarly, the real-life application was implemented by running the program completely through both Java programs, starting from the reporting of the incident to fixing it and restarting the program only to find out the same data once again.

However, there are some limitations associated with the results as well, which I wish to share openly. The program has been executed on Windows 11 only and the commands that are written in the README file for macOS and Linux operating systems have not been executed yet. There has not been any testing of large amount of data or usability by a real user.

## 5. Challenges and Solutions

**Two correct rules that did not fit together.** Deletion of an analyst could happen when there were no incidents for the analyst left open. In addition, an open incident could be marked as resolved, and then the resolution could be cancelled, and the incident returned back to the open state. Both rules make sense on their own. Used together, they led to the possibility of assignment of an open incident to a deleted analyst. The technical audit identified this problem by combining these two rules. The solution was to enable deletion of an analyst only if all the incidents were closed, since Closed is the final status.

**Results that depended on the computer's language.** The search turned texts into lower case with `toLowerCase()`. With Turkish language settings, a capital I becomes a different letter, so a search could miss an incident. The tests had not found this, because they only ran with the settings of one computer. The code now uses `Locale.ROOT`, and new tests switch to Turkish and Arabic settings. Conclusion: Even the most basic library function can rely on something other than what the program itself provides.

**A plan that did not fit.** The original plan was to create another class under the Repository interface. But while designing the stage 16, it was evident that this was not going to work out because there is a reference of objects present in other repositories, and the status change is done within the object itself. One service that saves everything together turned out simpler and safer. An interface makes a replacement possible, but that alone does not make it the right solution.

**A test that could not fail.** During the 4th stage of development, risk scoring was performed with assets which were always included in the exact same sequence. An error deliberately introduced into the system, using the weight of the last asset rather than the maximum, passed all the tests. The test that does not allow failure does not prove anything, therefore an additional test with assets in a different sequence was made.

**A commit that did not compile.** There was once a time when the newest commit in Git had only the new Main class without its packages while one enum file had been deleted in favor of an empty class. There were seventeen errors in different files according to the compiler. The reason behind this problem was discovered by observing common things in all the errors, and the file was recovered from Git. Now git status is checked prior to each commit.

## 6. Conclusion and Future Work

The result is an operational incident management application in which the key constraints are defined by the model, rather than by the user interface itself. In my opinion, this is the most valuable feature about this application: neither the workflow states, nor the validation, nor the read-only constraint can be avoided on any screen level, and all of these constraints exist only in one place.

There are obvious drawbacks as well. There is no log-in procedure, so any person who launches the application can make changes or remove anything, which is unreasonable for a security-related program. The data file is unencrypted. This software is created for use by a single user; in case two instances of this program run, the last closed window replaces another one's modifications. There may be two analysts with the same e-mail. Some setters are employed only for tests and may be deleted in order to simplify the code.

In my opinion, starting work on software development from the inside was the right choice; however, there were two rule deficiencies discovered too late, at the stage of an audit rather than rule-writing process stages. The description of interactions between the rules prior to coding could have helped detect them earlier.

The next steps follow from these weaknesses:

- a login with roles, so that only some users can close or delete incidents;
- a database, which would allow several users at the same time and faster searching;
- encryption of the saved data;
- a check for duplicate email and IP addresses.

I learned why related rules need testing together, not just separately. If I started again, I would document the workflow and deletion rules before coding and test their interactions earlier.

## References

Bloch, J. (2018) *Effective Java*. 3rd edn. Boston: Addison-Wesley.

Laigner, R., Mendonça, D., Garcia, A. and Kalinowski, M. (2022) ‘Cataloging dependency injection anti-patterns in software systems’, *Journal of Systems and Software*, 184, article 111125. Available at: <https://doi.org/10.1016/j.jss.2021.111125>.

Sánchez, A.B., Delgado-Pérez, P., Medina-Bulo, I. and Segura, S. (2022) ‘Mutation testing in the wild: findings from GitHub’, *Empirical Software Engineering*, 27, article 132. Available at: <https://doi.org/10.1007/s10664-022-10177-8>.

Shaked, A., Cherdantseva, Y., Burnap, P. and Maynard, P. (2023) ‘Operations-informed incident response playbooks’, *Computers & Security*, 134, article 103454. Available at: <https://doi.org/10.1016/j.cose.2023.103454>.

---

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

The first start shows invented sample data: 6 incidents, 4 assets, 2 analysts and 2 reporters.

### Where the data is saved

The data is saved in `cims-data.properties` in your home folder, for example `C:\Users\name`. This happens when you close the window, or with **File > Save data** (Ctrl+S).

- To start again with the sample data, close the program and delete this file.
- To use another file, write its name after the command: `java -cp out/app Main my-data.properties`
- If the file is damaged, the program explains the problem and does not start, so that it cannot overwrite your data.

## Project structure

```
src/
├── Main.java          starts the application
└── cims/
    ├── enums/         severity, category, status and its workflow
    ├── exceptions/    three exceptions for broken rules
    ├── model/         incidents, people, assets, investigation notes
    ├── repository/    storage in memory behind an interface
    ├── service/       business logic, statistics, saving, sample data
    ├── ui/            Swing windows, forms and tables
    └── util/          input checks, ids, date format
test/                  19 test classes, run with plain Java
docs/images/           screenshots
```

The interface calls the services, the services use the repositories, and the model contains the rules about single objects. See [PROJECT_ARCHITECTURE.md](PROJECT_ARCHITECTURE.md).

## Tests

19 test classes with 460 checks. They need no test library: each one is a normal class with a `main` method. In IntelliJ, open a class under `test/` and click the green triangle. For the command line and the results, see [TESTING_DOCUMENTATION.md](TESTING_DOCUMENTATION.md).

## Documents

| File | Content |
|---|---|
| [PROJECT_ARCHITECTURE.md](PROJECT_ARCHITECTURE.md) | Layers, class diagrams, design decisions |
| [TESTING_DOCUMENTATION.md](TESTING_DOCUMENTATION.md) | Test approach, results, problems found |
