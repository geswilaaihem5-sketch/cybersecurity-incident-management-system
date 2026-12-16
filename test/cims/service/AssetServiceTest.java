package cims.service;

import static cims.Checks.check;
import static cims.Checks.checkRejected;

import cims.Checks;
import cims.enums.IncidentCategory;
import cims.enums.IncidentStatus;
import cims.enums.Severity;
import cims.exceptions.EntityInUseException;
import cims.exceptions.EntityNotFoundException;
import cims.model.Asset;
import cims.model.Incident;
import cims.model.Reporter;
import cims.repository.InMemoryRepository;

import java.util.List;

/** Checks AssetService. Run main() to execute every check. */
public class AssetServiceTest {
    private static IncidentService incidents;
    private static AssetService assets;

    public static void main(String[] args) {
        testRegister();
        testInvalidAndUnknown();
        testDeleteAsset();
        Checks.finish();
    }

    private static void prepare() {
        incidents = new IncidentService(new InMemoryRepository<>());
        assets = new AssetService(new InMemoryRepository<>(), incidents);
    }

    private static void testRegister() {
        prepare();
        Asset server = assets.registerServer("Mail server", "10.0.0.5", "Linux");
        Asset laptop = assets.registerWorkstation("Finance laptop", "10.0.1.20", "Sam Klein");
        Asset firewall = assets.registerNetworkDevice("Main firewall", "10.0.0.1", "Firewall");
        check("server is created with data",
                "AS-001: Mail server (10.0.0.5), Server running Linux, criticality 3", server.toString());
        check("workstation is created with data",
                "AS-002: Finance laptop (10.0.1.20), Workstation used by Sam Klein, criticality 1", laptop.toString());
        check("network device is created with data",
                "AS-003: Main firewall (10.0.0.1), Network device of type Firewall, criticality 2",
                firewall.toString());
        check("all kinds in one list", List.of(server, laptop, firewall), assets.getAllAssets());
        check("getAsset", laptop, assets.getAsset("AS-002"));
    }

    private static void testInvalidAndUnknown() {
        prepare();
        checkRejected("invalid IP address", "IP address is not valid: 999.1.1.1",
                () -> assets.registerServer("Mail server", "999.1.1.1", "Linux"));
        check("invalid asset is not stored", 0, assets.getAllAssets().size());
        check("no number is lost after an error", "AS-001",
                assets.registerServer("Mail server", "10.0.0.5", "Linux").getId());
        checkRejected("unknown asset", EntityNotFoundException.class, "Asset AS-009 was not found",
                () -> assets.getAsset("AS-009"));
        checkRejected("delete unknown asset", EntityNotFoundException.class, "Asset AS-009 was not found",
                () -> assets.deleteAsset("AS-009"));
    }

    private static void testDeleteAsset() {
        prepare();
        Asset server = assets.registerServer("Mail server", "10.0.0.5", "Linux");
        Asset laptop = assets.registerWorkstation("Finance laptop", "10.0.1.20", "Sam Klein");
        Reporter reporter = new Reporter("RE-001", "Sam Klein", "sam.klein@example.com", "Finance");
        Incident first = incidents.reportIncident("Suspicious email", "Fake login link",
                Severity.HIGH, IncidentCategory.PHISHING, reporter);
        Incident second = incidents.reportIncident("Virus found", "On the mail server",
                Severity.HIGH, IncidentCategory.MALWARE, reporter);
        first.addAffectedAsset(server);
        second.addAffectedAsset(server);

        assets.deleteAsset(laptop.getId());
        check("asset without incidents can be deleted", List.of(server), assets.getAllAssets());
        checkRejected("asset with two open incidents", EntityInUseException.class,
                "Mail server cannot be deleted. Incidents not closed: 2", () -> assets.deleteAsset(server.getId()));

        resolve(first);
        checkRejected("a resolved incident still counts", EntityInUseException.class,
                "Mail server cannot be deleted. Incidents not closed: 2", () -> assets.deleteAsset(server.getId()));
        first.changeStatus(IncidentStatus.CLOSED);
        checkRejected("asset with one open incident left", EntityInUseException.class,
                "Mail server cannot be deleted. Incidents not closed: 1", () -> assets.deleteAsset(server.getId()));
        check("asset is still stored", List.of(server), assets.getAllAssets());

        resolve(second);
        second.changeStatus(IncidentStatus.CLOSED);
        assets.deleteAsset(server.getId());
        check("asset with closed incidents can be deleted", List.of(), assets.getAllAssets());
        check("closed incident still shows the asset", List.of(server), first.getAffectedAssets());
    }

    private static void resolve(Incident incident) {
        incident.changeStatus(IncidentStatus.IN_PROGRESS);
        incident.changeStatus(IncidentStatus.RESOLVED);
    }
}
