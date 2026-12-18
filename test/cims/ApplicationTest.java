package cims;

import static cims.Checks.check;
import static cims.Checks.checkRejected;

import cims.enums.IncidentCategory;
import cims.enums.IncidentStatus;
import cims.enums.Severity;
import cims.exceptions.EntityInUseException;
import cims.exceptions.InvalidStatusTransitionException;
import cims.model.Analyst;
import cims.model.Asset;
import cims.model.Incident;
import cims.model.Reporter;
import cims.repository.InMemoryRepository;
import cims.service.AssetService;
import cims.service.IncidentService;
import cims.service.PersonService;
import cims.service.ReportService;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Follows one incident through the whole application, with all services working together. */
public class ApplicationTest {

    public static void main(String[] args) throws IOException {
        IncidentService incidents = new IncidentService(new InMemoryRepository<>());
        AssetService assets = new AssetService(new InMemoryRepository<>(), incidents);
        PersonService people = new PersonService(new InMemoryRepository<>(), new InMemoryRepository<>(), incidents);
        ReportService reports = new ReportService(incidents);

        // An employee reports an incident.
        Reporter reporter = people.registerReporter("Sam Klein", "sam.klein@example.com", "Finance");
        Incident incident = incidents.reportIncident("Virus found", "Files are encrypted",
                Severity.CRITICAL, IncidentCategory.MALWARE, reporter);
        check("new incident", "INC-001 OPEN 4",
                incident.getId() + " " + incident.getStatus() + " " + incident.calculateRiskScore());

        // It is assigned, linked to a server and investigated.
        Analyst analyst = people.registerAnalyst("Alex Weber", "alex.weber@example.com", "Malware");
        Asset server = assets.registerServer("File server", "10.0.0.7", "Linux");
        incident.assignTo(analyst);
        incident.addAffectedAsset(server);
        checkRejected("cannot be resolved before work has started", InvalidStatusTransitionException.class,
                "Cannot change status from OPEN to RESOLVED", () -> incident.changeStatus(IncidentStatus.RESOLVED));
        incident.changeStatus(IncidentStatus.IN_PROGRESS);
        incident.addLog(analyst.getFullName(), "Server disconnected from the network");
        check("highest risk", List.of(incident), reports.getHighestRisks(5));
        check("risk score with a server", 12, incident.calculateRiskScore());

        // While it is not closed, nothing it needs can be deleted.
        checkRejected("analyst is needed", EntityInUseException.class,
                "Alex Weber cannot be deleted. Incidents not closed: 1", () -> people.deleteAnalyst("AN-001"));
        checkRejected("server is needed", EntityInUseException.class,
                "File server cannot be deleted. Incidents not closed: 1", () -> assets.deleteAsset("AS-001"));

        // It is resolved, reopened, resolved again and closed.
        incident.changeStatus(IncidentStatus.RESOLVED);
        incident.changeStatus(IncidentStatus.IN_PROGRESS);
        checkRejected("reopened: analyst is still needed", EntityInUseException.class,
                "Alex Weber cannot be deleted. Incidents not closed: 1", () -> people.deleteAnalyst("AN-001"));
        incident.changeStatus(IncidentStatus.RESOLVED);
        incident.changeStatus(IncidentStatus.CLOSED);
        check("closed incident is no risk any more", List.of(), reports.getHighestRisks(5));
        checkRejected("closed incident cannot be changed", IllegalStateException.class,
                "INC-001 is closed and cannot be changed", () -> incident.assignTo(analyst));

        // Now analyst and server can be deleted, but the incident keeps its history.
        people.deleteAnalyst("AN-001");
        assets.deleteAsset("AS-001");
        check("analyst and server are deleted", 0, people.getAllAnalysts().size() + assets.getAllAssets().size());
        check("history names the analyst", "Alex Weber", incident.getAssignedAnalyst().getFullName());
        check("history shows the server", List.of(server), incident.getAffectedAssets());
        check("history contains the note", 1, incident.getLogs().size());
        check("incident is found by text and status", List.of(incident),
                incidents.findIncidents("encrypted", Severity.CRITICAL, IncidentStatus.CLOSED));

        Path file = Files.createTempFile("cims-report", ".txt");
        try {
            reports.exportReport(file);
            String report = Files.readString(file);
            check("report counts the incident", true, report.contains("Total incidents: 1\nUnresolved incidents: 0\n"));
            check("report counts the status", true, report.contains("  CLOSED: 1\n"));
        } finally {
            Files.delete(file);
        }
        Checks.finish();
    }
}
