package cims.service;

import static cims.Checks.check;

import cims.Checks;
import cims.enums.IncidentCategory;
import cims.enums.IncidentStatus;
import cims.enums.Severity;
import cims.model.Analyst;
import cims.model.Asset;
import cims.model.Incident;
import cims.model.Reporter;
import cims.repository.InMemoryRepository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

/** Saves data, loads it into new services and compares both. Run main() to execute every check. */
public class StorageServiceTest {
    private static Path folder;
    private static Path file;
    private static IncidentService incidents;
    private static AssetService assets;
    private static PersonService people;
    private static StorageService storage;

    public static void main(String[] args) throws IOException {
        folder = Files.createTempDirectory("cims-storage");
        file = folder.resolve("data.properties");
        try {
            testEmptySystem();
            testSampleData();
            testSpecialText();
            testIdsContinue();
            testDeletedAnalystAndAsset();
            testDamagedFiles();
            testFailedSaveKeepsOldFile();
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(folder);
        }
        Checks.finish();
    }

    /** Creates empty services, as after a new start of the program. */
    private static void startProgram() {
        incidents = new IncidentService(new InMemoryRepository<>());
        assets = new AssetService(new InMemoryRepository<>(), incidents);
        people = new PersonService(new InMemoryRepository<>(), new InMemoryRepository<>(), incidents);
        storage = new StorageService(file, incidents, assets, people);
    }

    private static void saveAndRestart() throws IOException {
        storage.save();
        startProgram();
        storage.load();
    }

    /** Describes all stored data as text, so that two states can be compared. */
    private static String describeEverything() {
        StringBuilder text = new StringBuilder();
        people.getAllAnalysts().forEach(analyst -> text.append(analyst).append("\n"));
        people.getAllReporters().forEach(reporter -> text.append(reporter).append("\n"));
        assets.getAllAssets().forEach(asset -> text.append(asset).append("\n"));
        for (Incident incident : incidents.getAllIncidents()) {
            text.append(incident).append(" ").append(incident.getDescription()).append(" ")
                    .append(incident.getReportedAt()).append(" ").append(incident.getAffectedAssets()).append("\n");
            incident.getLogs().forEach(log ->
                    text.append(log.getTimestamp()).append(" ").append(log).append("\n"));
        }
        return text.toString();
    }

    private static void testEmptySystem() throws IOException {
        startProgram();
        check("no saved data at the first start", false, storage.hasSavedData());
        saveAndRestart();
        check("saved data is found", true, storage.hasSavedData());
        check("empty system stays empty", "", describeEverything());
    }

    private static void testSampleData() throws IOException {
        startProgram();
        DataSeeder.load(incidents, assets, people);
        String before = describeEverything();
        saveAndRestart();
        check("everything is the same after loading", before, describeEverything());
        check("statuses are kept", List.of(IncidentStatus.IN_PROGRESS, IncidentStatus.OPEN, IncidentStatus.RESOLVED,
                        IncidentStatus.IN_PROGRESS, IncidentStatus.OPEN, IncidentStatus.CLOSED),
                incidents.getAllIncidents().stream().map(Incident::getStatus).toList());

        Analyst alex = people.getAnalyst("AN-001");
        check("incident and list share one analyst object", true,
                incidents.getIncident("INC-001").getAssignedAnalyst() == alex);
        check("assigned incidents are found", 3, incidents.getIncidentsAssignedTo(alex).size());
        check("linked incidents are found", 2, incidents.getIncidentsAffecting(assets.getAsset("AS-004")).size());
        check("incident without analyst", false, incidents.getIncident("INC-002").isAssigned());
        check("only the data file is left in the folder", 1, folder.toFile().list().length);
    }

    private static void testSpecialText() throws IOException {
        startProgram();
        String text = "# first = line: C:\\temp\\new, 100 %\n! second line \u00e4\u00f6\u00fc \u4e2d \uD83D\uDD12\tend";
        Reporter reporter = people.registerReporter("J\u00f6rg, M\u00fcller", "joerg@example.com", "R&D = \"IT\"");
        Incident incident = incidents.reportIncident("Title, with = signs", text,
                Severity.LOW, IncidentCategory.MALWARE, reporter);
        incident.addLog(LocalDateTime.of(2026, 12, 16, 9, 30, 15, 123_456_789), "Analyst", text);
        String before = describeEverything();
        saveAndRestart();
        check("special characters and line breaks are kept", text,
                incidents.getIncident("INC-001").getDescription());
        check("all texts and exact times are kept", before, describeEverything());
    }

    private static void testIdsContinue() throws IOException {
        startProgram();
        DataSeeder.load(incidents, assets, people);
        incidents.deleteIncident("INC-006");
        saveAndRestart();
        Reporter reporter = people.registerReporter("New Reporter", "new@example.com", "Sales");
        check("reporter ids continue", "RE-003", reporter.getId());
        check("analyst ids continue", "AN-003",
                people.registerAnalyst("New Analyst", "analyst@example.com", "Forensics").getId());
        check("asset ids continue", "AS-005",
                assets.registerServer("New server", "10.0.0.9", "Linux").getId());
        check("the id of a deleted incident is not used again", "INC-007",
                incidents.reportIncident("New", "New", Severity.LOW, IncidentCategory.MALWARE, reporter).getId());
    }

    private static void testDeletedAnalystAndAsset() throws IOException {
        startProgram();
        Reporter reporter = people.registerReporter("Sam Klein", "sam.klein@example.com", "Finance");
        Analyst analyst = people.registerAnalyst("Alex Weber", "alex.weber@example.com", "Malware");
        Asset server = assets.registerServer("Mail server", "10.0.0.5", "Linux");
        Incident incident = incidents.reportIncident("Virus", "Virus found",
                Severity.HIGH, IncidentCategory.MALWARE, reporter);
        incident.assignTo(analyst);
        incident.addAffectedAsset(server);
        incident.changeStatus(IncidentStatus.IN_PROGRESS);
        incident.changeStatus(IncidentStatus.RESOLVED);
        incident.changeStatus(IncidentStatus.CLOSED);
        people.deleteAnalyst(analyst.getId());
        assets.deleteAsset(server.getId());

        saveAndRestart();
        saveAndRestart();
        Incident loaded = incidents.getIncident("INC-001");
        check("closed incident still names the deleted analyst", "Alex Weber",
                loaded.getAssignedAnalyst().getFullName());
        check("closed incident still shows the deleted asset", "Mail server",
                loaded.getAffectedAssets().get(0).getName());
        check("deleted analyst and asset do not come back", 0,
                people.getAllAnalysts().size() + assets.getAllAssets().size());
        check("a new analyst does not get the old id", "AN-002",
                people.registerAnalyst("Robin Maier", "robin.maier@example.com", "Networks").getId());
    }

    private static void testDamagedFiles() throws IOException {
        startProgram();
        DataSeeder.load(incidents, assets, people);
        storage.save();
        String good = Files.readString(file);
        checkDamaged("missing entry", "Missing entry INC-003.title", good.replaceAll("INC-003\\.title=.*", ""));
        checkDamaged("empty required value", "Title must not be empty",
                good.replaceAll("INC-003\\.title=.*", "INC-003.title="));
        checkDamaged("invalid email", "Email is not valid: wrong",
                good.replaceAll("AN-001\\.email=.*", "AN-001.email=wrong"));
        checkDamaged("unknown asset type", "Unknown asset type: Toaster",
                good.replace("AS-001.type=Server", "AS-001.type=Toaster"));
        checkDamaged("unknown severity", "No enum constant cims.enums.Severity.HUGE",
                good.replace("INC-001.severity=HIGH", "INC-001.severity=HUGE"));
        checkDamaged("invalid date", "Text 'yesterday' could not be parsed at index 0",
                good.replaceAll("INC-001\\.reportedAt=.*", "INC-001.reportedAt=yesterday"));
        checkDamaged("invalid number", "For input string: \"many\"",
                good.replaceAll("incidents\\.lastNumber=.*", "incidents.lastNumber=many"));
        checkDamaged("empty file", "Missing entry incidents", "");
    }

    private static void checkDamaged(String name, String expectedReason, String content) throws IOException {
        Files.writeString(file, content);
        startProgram();
        try {
            storage.load();
            check(name, expectedReason, "no exception");
        } catch (IOException e) {
            check(name, "The file contains invalid data: " + expectedReason, e.getMessage());
        }
        check(name + ": nothing is loaded and the file is unchanged", content,
                describeEverything() + Files.readString(file));
    }

    private static void testFailedSaveKeepsOldFile() throws IOException {
        startProgram();
        storage.save();
        String before = Files.readString(file);
        people.registerAnalyst("Alex Weber", "alex.weber@example.com", "Malware");

        // A folder with the name of the temporary file makes writing impossible.
        Path obstacle = Files.createDirectory(folder.resolve("data.properties.tmp"));
        boolean failed = false;
        try {
            storage.save();
        } catch (IOException e) {
            failed = true;
        }
        Files.delete(obstacle);
        check("a failed save is reported", true, failed);
        check("a failed save keeps the old file", before, Files.readString(file));
    }
}
