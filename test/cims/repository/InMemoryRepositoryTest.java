package cims.repository;

import static cims.Checks.check;
import static cims.Checks.checkRejected;

import cims.Checks;
import cims.enums.IncidentCategory;
import cims.enums.Severity;
import cims.model.Analyst;
import cims.model.Asset;
import cims.model.Incident;
import cims.model.Person;
import cims.model.Reporter;
import cims.model.Server;
import cims.model.Workstation;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Checks the in-memory storage with all kinds of objects. Run main() to execute every check. */
public class InMemoryRepositoryTest {
    private static final Server SERVER = new Server("AS-001", "Mail server", "10.0.0.5", "Linux");
    private static final Workstation LAPTOP = new Workstation("AS-002", "Laptop", "10.0.1.20", "Sam Klein");
    private static final Analyst ANALYST = new Analyst("AN-001", "Alex Weber", "alex.weber@example.com", "Malware");
    private static final Reporter REPORTER = new Reporter("RE-001", "Sam Klein", "sam.klein@example.com", "Finance");

    public static void main(String[] args) {
        testEmptyRepository();
        testSaveAndFind();
        testDuplicateIds();
        testDelete();
        testReturnedListIsReadOnly();
        testOtherTypes();
        Checks.finish();
    }

    private static void testEmptyRepository() {
        Repository<Asset> assets = new InMemoryRepository<>();
        check("empty repository has no items", List.of(), assets.findAll());
        check("unknown id gives empty result", Optional.empty(), assets.findById("AS-001"));
        check("null id gives empty result", Optional.empty(), assets.findById(null));
    }

    private static void testSaveAndFind() {
        Repository<Asset> assets = new InMemoryRepository<>();
        assets.save(LAPTOP);
        assets.save(SERVER);
        check("findById returns the saved object", true, assets.findById("AS-001").get() == SERVER);
        check("findAll keeps the order of saving", List.of(LAPTOP, SERVER), assets.findAll());
        checkRejected("save rejects null", "Item must not be empty", () -> assets.save(null));
    }

    private static void testDuplicateIds() {
        Repository<Asset> assets = new InMemoryRepository<>();
        assets.save(SERVER);
        Server other = new Server("AS-001", "Web server", "10.0.0.6", "Linux");
        checkRejected("different item with same id", "ID AS-001 is already in use", () -> assets.save(other));
        check("first item is kept", true, assets.findById("AS-001").get() == SERVER);
        assets.save(SERVER);
        check("saving the same item again changes nothing", List.of(SERVER), assets.findAll());
    }

    private static void testDelete() {
        Repository<Asset> assets = new InMemoryRepository<>();
        assets.save(SERVER);
        assets.save(LAPTOP);
        check("delete existing item", true, assets.deleteById("AS-001"));
        check("only the other item is left", List.of(LAPTOP), assets.findAll());
        check("delete the same id again", false, assets.deleteById("AS-001"));
    }

    private static void testReturnedListIsReadOnly() {
        Repository<Asset> assets = new InMemoryRepository<>();
        assets.save(SERVER);
        checkRejected("returned list is read-only", UnsupportedOperationException.class, null,
                () -> assets.findAll().clear());
        check("item is still stored", List.of(SERVER), assets.findAll());
    }

    private static void testOtherTypes() {
        Repository<Person> people = new InMemoryRepository<>();
        people.save(ANALYST);
        people.save(REPORTER);
        check("one repository holds both kinds of people", List.of(ANALYST, REPORTER), people.findAll());

        Repository<Incident> incidents = new InMemoryRepository<>();
        Incident incident = new Incident("INC-001", "Suspicious email", "Fake login link", Severity.HIGH,
                IncidentCategory.PHISHING, REPORTER, LocalDateTime.of(2026, 12, 16, 9, 30));
        incidents.save(incident);
        incident.setSeverity(Severity.CRITICAL);
        check("a stored incident shows later changes", Severity.CRITICAL,
                incidents.findById("INC-001").get().getSeverity());
    }
}
