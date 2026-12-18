# Testing Documentation

## Summary

| | |
|---|---|
| Test classes | 19 |
| Checks | 460 passed, 0 failed |
| Last complete run | 2026-12-16, JDK 27 and JDK 21.0.2 on Windows 11, from the command line |
| Compiled for | Java 21 and Java 27, without errors |

## How to run the tests

**In IntelliJ:** open a class under `test/` whose name ends in `Test` and click the green triangle next to `main`.

**All tests in Windows PowerShell**, in the project folder, with a JDK 21 or newer:

```powershell
javac -d out/test (Get-ChildItem src, test -Recurse -Filter *.java).FullName
```

```powershell
Get-ChildItem test -Recurse -Filter *Test.java | ForEach-Object { $name = $_.FullName.Substring((Resolve-Path test).Path.Length + 1).Replace('\', '.').Replace('.java', ''); "$name`: $(java -cp out/test $name | Select-Object -Last 1)" }
```

Each check prints `PASS` or `FAIL`. The last line shows the totals, and the exit code is 1 if a check failed.

## Approach

The tests are normal classes with a `main` method and share the small helper `Checks`. JUnit is the usual tool, but it is an external library, and the project is meant to run with a JDK alone.

Four kinds of checks were used:

1. **Automatic tests of single classes.** Valid input, invalid input and special cases such as empty lists, unknown ids or `null`.
2. **A test of all services together.** `ApplicationTest` follows one incident from the report to closing.
3. **The real window.** A temporary program started the application, pressed the buttons and read the results. Screenshots were inspected at two window sizes. This program is not part of the project.
4. **Planted bugs.** A bug was added to a temporary copy of the code on purpose. If the tests still passed, they were not good enough.

## Automatic tests

| Test class | Checks | What it covers |
|---|---|---|
| `ApplicationTest` | 16 | One incident through all services, including reopening, refused and allowed deletions, and export |
| `enums.IncidentStatusTest` | 20 | All 16 combinations of the workflow; which statuses are unresolved |
| `model.IncidentTest` | 79 | Creation, invalid values, editing, people, status, assets, risk score, closed incidents |
| `model.PersonTest` | 30 | Analysts and reporters, emails, editing, polymorphism |
| `model.AssetTest` | 37 | All kinds of asset, IP addresses, editing, polymorphism |
| `model.InvestigationLogTest` | 18 | Notes, their order, protection against changes |
| `repository.InMemoryRepositoryTest` | 16 | Saving, finding, duplicate ids, deleting |
| `service.IncidentServiceTest` | 29 | Ids, search, filters, deleting, Turkish language setting |
| `service.AssetServiceTest` | 17 | Registering; deletion rule |
| `service.PersonServiceTest` | 21 | Registering; deletion rule |
| `service.ReportServiceTest` | 12 | Counts, highest risks, complete report text, file |
| `service.DataSeederTest` | 7 | Sample data |
| `service.StorageServiceTest` | 38 | Saving and loading, special characters, ids, deleted people and assets, damaged files, failed saving |
| `ui.DashboardPanelTest` | 14 | Numbers and table after changes, Turkish language setting |
| `ui.IncidentPanelTest` | 29 | List, filters, buttons, closed incidents, plain text instead of HTML |
| `ui.IncidentFormTest` | 20 | New and existing incidents, invalid input |
| `ui.IncidentDetailsPanelTest` | 35 | Status buttons, analyst, assets, notes, closed incidents |
| `ui.AssetAndPeoplePanelTest` | 15 | Tables and buttons of both screens |
| `util.IdGeneratorTest` | 7 | Ids without gaps, Arabic language setting |

### Selected cases

| Case | Expected and actual result |
|---|---|
| Incident with an empty title | `Title must not be empty`; nothing is stored |
| IP address `10.0.0.300` | `IP address is not valid: 10.0.0.300` |
| Change from `OPEN` to `RESOLVED` | `Cannot change status from OPEN to RESOLVED` |
| Change the title of a closed incident | `INC-001 is closed and cannot be changed` |
| Critical incident on a server | risk score 12 |
| Search for `  DATABASE ` | finds `Open database port` |
| Delete an analyst with one resolved incident | `Alex Weber cannot be deleted. Incidents not closed: 1` |
| Data file with the severity `HUGE` | `The file contains invalid data: No enum constant cims.enums.Severity.HUGE`; nothing is loaded |
| Title `<html><h1>Big</h1>` | shown exactly as typed |

## Tests in the real window

| Run | Result |
|---|---|
| Report, edit, cancel and delete incidents | Only confirmed changes were made; the dashboard was up to date |
| Work on an incident, with and without input | Clear message for every mistake; changes visible in the list |
| Add, edit and delete assets and people | Input was kept after an error; used items were not deleted |
| Complete run over all tabs | Correct data everywhere; ids without gaps |
| Save the report: new file, replace with No and Yes, missing folder, cancel | As expected; the saved file was read and is correct |
| Save with the menu and by closing, then start again | All data is back |
| Saving is impossible, then close the window | Clear message; with No the window stays open |
| Close an incident, then start the program again | The inputs disappear at once; the incident is still read-only |
| Start with a damaged data file | Clear message; the file is not changed |

## Problems found by testing

| Problem | Found by | Solution |
|---|---|---|
| A bug planted in the risk score was not noticed | planted bug | An additional check with the assets in another order |
| The Clear button crashed, because lists made with `List.of` reject `null` in a search | automatic test | `null` is checked first |
| Filter texts were cut off, and one field had a different font | screenshot | Wider boxes, same font |
| Long notes could not be read completely | screenshot | Text area with line breaks instead of a table |
| Invalid input used up an id | complete run | The id counts as used only after saving |
| The message for a missing folder showed only the path | real window | Clearer message |
| Search, texts and ids depended on the language of the computer | audit | `Locale.ROOT`, three new checks |
| A forbidden report file name caused an error without a message | audit, real window | The error is caught and explained |
| A reopened incident could belong to a deleted analyst or asset | audit | Deleting is allowed only when all incidents are closed |

## What was not tested

- macOS and Linux. The program was only run on Windows 11.
- A sudden stop, such as a power cut, while the data is being saved.
- Large amounts of data, such as thousands of incidents.
- Use by real users. Nobody has rated how easy the program is to use.
- Screen readers and other aids for accessibility.
