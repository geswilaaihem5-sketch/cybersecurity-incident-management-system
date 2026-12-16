package cims.service;

import static cims.Checks.check;
import static cims.Checks.checkRejected;

import cims.Checks;
import cims.enums.IncidentCategory;
import cims.enums.IncidentStatus;
import cims.enums.Severity;
import cims.exceptions.EntityInUseException;
import cims.exceptions.EntityNotFoundException;
import cims.model.Analyst;
import cims.model.Incident;
import cims.model.Reporter;
import cims.repository.InMemoryRepository;

import java.util.List;

/** Checks PersonService. Run main() to execute every check. */
public class PersonServiceTest {
    private static IncidentService incidents;
    private static PersonService people;

    public static void main(String[] args) {
        testRegister();
        testInvalidPersonIsNotStored();
        testUnknownIds();
        testDeleteAnalyst();
        Checks.finish();
    }

    private static void prepare() {
        incidents = new IncidentService(new InMemoryRepository<>());
        people = new PersonService(new InMemoryRepository<>(), new InMemoryRepository<>(), incidents);
    }

    private static void testRegister() {
        prepare();
        Analyst first = people.registerAnalyst("Alex Weber", "alex.weber@example.com", "Malware");
        Analyst second = people.registerAnalyst("Robin Maier", "robin.maier@example.com", "Networks");
        Reporter reporter = people.registerReporter("Sam Klein", "sam.klein@example.com", "Finance");
        check("analyst ids", "AN-001 AN-002", first.getId() + " " + second.getId());
        check("reporters have their own ids", "RE-001", reporter.getId());
        check("analyst data is passed on", "Malware", first.getSpecialisation());
        check("reporter data is passed on", "Finance", reporter.getDepartment());
        check("getAllAnalysts", List.of(first, second), people.getAllAnalysts());
        check("getAllReporters", List.of(reporter), people.getAllReporters());
        check("getAnalyst", second, people.getAnalyst("AN-002"));
        check("getReporter", reporter, people.getReporter("RE-001"));
    }

    private static void testInvalidPersonIsNotStored() {
        prepare();
        checkRejected("invalid email", "Email is not valid: wrong",
                () -> people.registerAnalyst("Alex Weber", "wrong", "Malware"));
        check("invalid analyst is not stored", 0, people.getAllAnalysts().size());
        check("no number is lost after an error", "AN-001",
                people.registerAnalyst("Alex Weber", "alex.weber@example.com", "Malware").getId());
    }

    private static void testUnknownIds() {
        prepare();
        checkRejected("unknown analyst", EntityNotFoundException.class, "Analyst AN-009 was not found",
                () -> people.getAnalyst("AN-009"));
        checkRejected("unknown reporter", EntityNotFoundException.class, "Reporter RE-009 was not found",
                () -> people.getReporter("RE-009"));
        checkRejected("delete unknown analyst", EntityNotFoundException.class, "Analyst AN-009 was not found",
                () -> people.deleteAnalyst("AN-009"));
    }

    private static void testDeleteAnalyst() {
        prepare();
        Analyst busy = people.registerAnalyst("Alex Weber", "alex.weber@example.com", "Malware");
        Analyst free = people.registerAnalyst("Robin Maier", "robin.maier@example.com", "Networks");
        Reporter reporter = people.registerReporter("Sam Klein", "sam.klein@example.com", "Finance");
        Incident incident = incidents.reportIncident("Suspicious email", "Fake login link",
                Severity.HIGH, IncidentCategory.PHISHING, reporter);
        incident.assignTo(busy);

        people.deleteAnalyst(free.getId());
        check("analyst without incidents can be deleted", List.of(busy), people.getAllAnalysts());
        checkRejected("analyst with open incident", EntityInUseException.class,
                "Alex Weber cannot be deleted. Incidents not closed: 1", () -> people.deleteAnalyst(busy.getId()));
        incident.changeStatus(IncidentStatus.IN_PROGRESS);
        checkRejected("analyst with incident in progress", EntityInUseException.class,
                "Alex Weber cannot be deleted. Incidents not closed: 1", () -> people.deleteAnalyst(busy.getId()));
        check("busy analyst is still stored", List.of(busy), people.getAllAnalysts());

        incident.changeStatus(IncidentStatus.RESOLVED);
        checkRejected("analyst with resolved incident, which could be reopened", EntityInUseException.class,
                "Alex Weber cannot be deleted. Incidents not closed: 1", () -> people.deleteAnalyst(busy.getId()));

        incident.changeStatus(IncidentStatus.CLOSED);
        people.deleteAnalyst(busy.getId());
        check("analyst with closed incident can be deleted", List.of(), people.getAllAnalysts());
        check("closed incident still names the analyst", "Alex Weber",
                incident.getAssignedAnalyst().getFullName());
    }
}
