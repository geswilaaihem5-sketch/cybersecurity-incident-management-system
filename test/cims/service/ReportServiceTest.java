package cims.service;

import static cims.Checks.check;

import cims.Checks;
import cims.enums.IncidentCategory;
import cims.enums.IncidentStatus;
import cims.enums.Severity;
import cims.model.Incident;
import cims.model.Reporter;
import cims.model.Server;
import cims.repository.InMemoryRepository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** Checks ReportService. Run main() to execute every check. */
public class ReportServiceTest {
    private static final LocalDateTime CREATED = LocalDateTime.of(2026, 12, 16, 9, 30);

    private static IncidentService incidents;
    private static ReportService reports;

    public static void main(String[] args) throws IOException {
        testWithoutIncidents();
        testCounts();
        testHighestRisks();
        testReportText();
        testExport();
        Checks.finish();
    }

    private static void prepareEmpty() {
        incidents = new IncidentService(new InMemoryRepository<>());
        reports = new ReportService(incidents);
    }

    /** Risk scores: INC-001 = 3, INC-002 = 6, INC-003 = 4 (resolved), INC-004 = 3. */
    private static void prepareFour() {
        prepareEmpty();
        report("Suspicious email", Severity.HIGH);
        report("Virus found", Severity.MEDIUM).addAffectedAsset(
                new Server("AS-001", "Mail server", "10.0.0.5", "Linux"));
        Incident resolved = report("Open database port", Severity.CRITICAL);
        resolved.changeStatus(IncidentStatus.IN_PROGRESS);
        resolved.changeStatus(IncidentStatus.RESOLVED);
        report("Unknown login", Severity.HIGH).changeStatus(IncidentStatus.IN_PROGRESS);
    }

    private static Incident report(String title, Severity severity) {
        Reporter reporter = new Reporter("RE-001", "Sam Klein", "sam.klein@example.com", "Finance");
        return incidents.reportIncident(title, "Description", severity, IncidentCategory.MALWARE, reporter);
    }

    private static void testWithoutIncidents() {
        prepareEmpty();
        check("no incidents: every severity is 0",
                Map.of(Severity.LOW, 0, Severity.MEDIUM, 0, Severity.HIGH, 0, Severity.CRITICAL, 0),
                reports.countBySeverity());
        check("no incidents: no risks", List.of(), reports.getHighestRisks(5));
        check("no incidents: report says None", true, reports.createReport(CREATED).endsWith("  None\n"));
    }

    private static void testCounts() {
        prepareFour();
        check("count by severity",
                Map.of(Severity.LOW, 0, Severity.MEDIUM, 1, Severity.HIGH, 2, Severity.CRITICAL, 1),
                reports.countBySeverity());
        check("count by status",
                Map.of(IncidentStatus.OPEN, 2, IncidentStatus.IN_PROGRESS, 1,
                        IncidentStatus.RESOLVED, 1, IncidentStatus.CLOSED, 0),
                reports.countByStatus());
    }

    private static void testHighestRisks() {
        prepareFour();
        check("highest risk first, resolved left out, equal scores keep their order",
                List.of("INC-002", "INC-001", "INC-004"), ids(reports.getHighestRisks(5)));
        check("limit is respected", List.of("INC-002"), ids(reports.getHighestRisks(1)));
    }

    private static List<String> ids(List<Incident> incidents) {
        return incidents.stream().map(Incident::getId).toList();
    }

    private static void testReportText() {
        prepareFour();
        String expected = """
                CYBERSECURITY INCIDENT REPORT
                Created: 2026-12-16 09:30

                Total incidents: 4
                Unresolved incidents: 3

                Incidents by severity
                  LOW: 0
                  MEDIUM: 1
                  HIGH: 2
                  CRITICAL: 1

                Incidents by status
                  OPEN: 2
                  IN_PROGRESS: 1
                  RESOLVED: 1
                  CLOSED: 0

                Highest risks (unresolved, at most 5)
                  Risk 6: INC-002 Virus found
                  Risk 3: INC-001 Suspicious email
                  Risk 3: INC-004 Unknown login
                """;
        check("complete report text", expected, reports.createReport(CREATED));
    }

    /** Writes only into a new temporary folder, which is removed at the end. */
    private static void testExport() throws IOException {
        prepareEmpty();
        report("Gefälschte E-Mail", Severity.HIGH);
        Path folder = Files.createTempDirectory("cims-test");
        Path file = folder.resolve("report.txt");
        try {
            Files.writeString(file, "old text ".repeat(200));
            reports.exportReport(file);
            String written = Files.readString(file);
            check("file starts with the title", true, written.startsWith("CYBERSECURITY INCIDENT REPORT\n"));
            check("file contains special letters", true, written.contains("Risk 3: INC-001 Gefälschte E-Mail"));
            check("old content is replaced", false, written.contains("old text"));

            String result = "no exception";
            try {
                reports.exportReport(folder.resolve("missing").resolve("report.txt"));
            } catch (NoSuchFileException e) {
                result = "NoSuchFileException";
            }
            check("missing folder is reported", "NoSuchFileException", result);
        } finally {
            Files.deleteIfExists(file);
            Files.delete(folder);
        }
    }
}
