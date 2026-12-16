package cims.service;

import static cims.Checks.check;
import static cims.Checks.checkRejected;

import cims.Checks;
import cims.enums.IncidentCategory;
import cims.enums.IncidentStatus;
import cims.enums.Severity;
import cims.exceptions.EntityNotFoundException;
import cims.model.Analyst;
import cims.model.Incident;
import cims.model.Reporter;
import cims.model.Server;
import cims.repository.InMemoryRepository;

import java.util.List;
import java.util.Locale;

/** Checks IncidentService. Run main() to execute every check. */
public class IncidentServiceTest {
    private static final Reporter REPORTER =
            new Reporter("RE-001", "Sam Klein", "sam.klein@example.com", "Finance");

    private static IncidentService service;
    private static Incident email;
    private static Incident virus;
    private static Incident port;

    public static void main(String[] args) {
        testReportIncident();
        testGetIncident();
        testSearchByText();
        testFilters();
        testIncidentsOfAnalystAndAsset();
        testDelete();
        testSearchOnTurkishComputer();
        Checks.finish();
    }

    /** Starts every test with the same three incidents. */
    private static void prepare() {
        service = new IncidentService(new InMemoryRepository<>());
        email = service.reportIncident("Suspicious email", "Fake login link",
                Severity.HIGH, IncidentCategory.PHISHING, REPORTER);
        virus = service.reportIncident("Virus found", "Came with an email attachment",
                Severity.LOW, IncidentCategory.MALWARE, REPORTER);
        port = service.reportIncident("Open database port", "Reachable from the internet",
                Severity.HIGH, IncidentCategory.MISCONFIGURATION, REPORTER);
        port.changeStatus(IncidentStatus.IN_PROGRESS);
    }

    private static void testReportIncident() {
        prepare();
        check("first id", "INC-001", email.getId());
        check("third id", "INC-003", port.getId());
        check("title is passed on", "Suspicious email", email.getTitle());
        check("reporter is passed on", REPORTER, email.getReportedBy());
        check("all incidents are stored", List.of(email, virus, port), service.getAllIncidents());
        checkRejected("invalid incident is rejected", "Title must not be empty",
                () -> service.reportIncident("", "D", Severity.LOW, IncidentCategory.MALWARE, REPORTER));
        check("rejected incident is not stored", 3, service.getAllIncidents().size());
        Incident next = service.reportIncident("New", "New", Severity.LOW, IncidentCategory.MALWARE, REPORTER);
        check("no number is lost after an error", "INC-004", next.getId());
    }

    private static void testGetIncident() {
        prepare();
        check("getIncident returns the stored object", true, service.getIncident("INC-002") == virus);
        checkRejected("unknown id", EntityNotFoundException.class, "Incident INC-999 was not found",
                () -> service.getIncident("INC-999"));
    }

    private static void testSearchByText() {
        prepare();
        check("search in title and description", List.of(email, virus), service.findIncidents("email", null, null));
        check("search ignores case and spaces", List.of(port), service.findIncidents("  DATABASE ", null, null));
        check("search by id", List.of(virus), service.findIncidents("inc-002", null, null));
        check("search without match", List.of(), service.findIncidents("laptop", null, null));
        check("blank text means all", List.of(email, virus, port), service.findIncidents(" ", null, null));
        check("no filter means all", List.of(email, virus, port), service.findIncidents(null, null, null));
    }

    /** In Turkish, a capital I becomes a lower-case letter without a dot, so "INC" would not match "inc". */
    private static void testSearchOnTurkishComputer() {
        Locale.setDefault(Locale.forLanguageTag("tr-TR"));
        prepare();
        check("search by id on a Turkish computer", List.of(virus), service.findIncidents("inc-002", null, null));
    }

    private static void testFilters() {
        prepare();
        check("filter by severity", List.of(email, port), service.findIncidents(null, Severity.HIGH, null));
        check("filter by status", List.of(email, virus), service.findIncidents(null, null, IncidentStatus.OPEN));
        check("severity and status together", List.of(port),
                service.findIncidents(null, Severity.HIGH, IncidentStatus.IN_PROGRESS));
        check("text, severity and status together", List.of(email),
                service.findIncidents("email", Severity.HIGH, IncidentStatus.OPEN));
    }

    private static void testIncidentsOfAnalystAndAsset() {
        prepare();
        Analyst analyst = new Analyst("AN-001", "Alex Weber", "alex.weber@example.com", "Malware");
        Server server = new Server("AS-001", "Mail server", "10.0.0.5", "Linux");
        check("analyst without incidents", List.of(), service.getIncidentsAssignedTo(analyst));
        check("asset without incidents", List.of(), service.getIncidentsAffecting(server));
        email.assignTo(analyst);
        port.assignTo(analyst);
        virus.addAffectedAsset(server);
        check("incidents of analyst", List.of(email, port), service.getIncidentsAssignedTo(analyst));
        check("incidents of asset", List.of(virus), service.getIncidentsAffecting(server));
        port.changeStatus(IncidentStatus.RESOLVED);
        check("countUnresolved skips resolved", 2, IncidentService.countUnresolved(service.getAllIncidents()));
    }

    private static void testDelete() {
        prepare();
        service.deleteIncident("INC-001");
        check("deleted incident is gone", List.of(virus, port), service.getAllIncidents());
        checkRejected("deleting it again", EntityNotFoundException.class, "Incident INC-001 was not found",
                () -> service.deleteIncident("INC-001"));
        Incident next = service.reportIncident("New", "New", Severity.LOW, IncidentCategory.MALWARE, REPORTER);
        check("a deleted id is not used again", "INC-004", next.getId());
    }
}
