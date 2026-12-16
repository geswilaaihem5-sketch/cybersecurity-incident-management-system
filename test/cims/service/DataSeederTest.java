package cims.service;

import static cims.Checks.check;

import cims.Checks;
import cims.enums.IncidentStatus;
import cims.enums.Severity;
import cims.repository.InMemoryRepository;

import java.util.Map;

/** Checks the sample data. Run main() to execute every check. */
public class DataSeederTest {

    public static void main(String[] args) {
        IncidentService incidents = new IncidentService(new InMemoryRepository<>());
        AssetService assets = new AssetService(new InMemoryRepository<>(), incidents);
        PersonService people = new PersonService(new InMemoryRepository<>(), new InMemoryRepository<>(), incidents);
        ReportService reports = new ReportService(incidents);
        DataSeeder.load(incidents, assets, people);

        check("incidents", 6, incidents.getAllIncidents().size());
        check("assets", 4, assets.getAllAssets().size());
        check("analysts", 2, people.getAllAnalysts().size());
        check("reporters", 2, people.getAllReporters().size());
        check("severities",
                Map.of(Severity.LOW, 1, Severity.MEDIUM, 2, Severity.HIGH, 2, Severity.CRITICAL, 1),
                reports.countBySeverity());
        check("statuses",
                Map.of(IncidentStatus.OPEN, 2, IncidentStatus.IN_PROGRESS, 2,
                        IncidentStatus.RESOLVED, 1, IncidentStatus.CLOSED, 1),
                reports.countByStatus());
        check("highest risk score", 12, reports.getHighestRisks(1).get(0).calculateRiskScore());
        Checks.finish();
    }
}
