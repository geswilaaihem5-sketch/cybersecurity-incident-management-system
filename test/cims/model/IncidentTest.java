package cims.model;

import static cims.Checks.check;
import static cims.Checks.checkRejected;

import cims.Checks;
import cims.enums.IncidentCategory;
import cims.enums.IncidentStatus;
import cims.enums.Severity;
import cims.exceptions.InvalidStatusTransitionException;

import java.time.LocalDateTime;
import java.util.List;

/** Checks the Incident class without any test library. Run main() to execute every check. */
public class IncidentTest {
    private static final LocalDateTime REPORTED = LocalDateTime.of(2026, 12, 16, 9, 30);
    private static final Reporter REPORTER =
            new Reporter("RE-001", "Sam Klein", "sam.klein@example.com", "Finance");
    private static final Analyst ANALYST =
            new Analyst("AN-001", "Alex Weber", "alex.weber@example.com", "Malware");
    private static final Server SERVER = new Server("AS-001", "Mail server", "10.0.0.5", "Linux");
    private static final Workstation WORKSTATION =
            new Workstation("AS-002", "Finance laptop", "10.0.1.20", "Sam Klein");
    private static final NetworkDevice FIREWALL =
            new NetworkDevice("AS-003", "Main firewall", "10.0.0.1", "Firewall");

    public static void main(String[] args) {
        testCreationSetsEveryField();
        testSettersChangeValues();
        testUpdateDetails();
        testSurroundingSpacesAreRemoved();
        testConstructorRejectsInvalidData();
        testSettersRejectInvalidData();
        testAssignment();
        testStatusWorkflow();
        testForbiddenStatusChange();
        testClosedIncidentIsReadOnly();
        testAffectedAssets();
        testRiskScore();
        testEnumIntegration();
        testToString();
        Checks.finish();
    }

    private static Incident sampleIncident() {
        return new Incident("INC-001", "Suspicious email", "Employee received a fake login link",
                Severity.HIGH, IncidentCategory.PHISHING, REPORTER, REPORTED);
    }

    private static void testCreationSetsEveryField() {
        Incident incident = sampleIncident();
        check("constructor sets id", "INC-001", incident.getId());
        check("constructor sets title", "Suspicious email", incident.getTitle());
        check("constructor sets description", "Employee received a fake login link", incident.getDescription());
        check("constructor sets severity", Severity.HIGH, incident.getSeverity());
        check("constructor sets category", IncidentCategory.PHISHING, incident.getCategory());
        check("constructor sets reported date", REPORTED, incident.getReportedAt());
        check("constructor sets reporter", REPORTER, incident.getReportedBy());
        check("new incident starts OPEN", IncidentStatus.OPEN, incident.getStatus());
    }

    private static void testSettersChangeValues() {
        Incident incident = sampleIncident();
        incident.setTitle("Phishing campaign");
        incident.setDescription("Ten employees received the link");
        incident.setSeverity(Severity.CRITICAL);
        incident.setCategory(IncidentCategory.DATA_BREACH);
        check("setTitle", "Phishing campaign", incident.getTitle());
        check("setDescription", "Ten employees received the link", incident.getDescription());
        check("setSeverity", Severity.CRITICAL, incident.getSeverity());
        check("setCategory", IncidentCategory.DATA_BREACH, incident.getCategory());
    }

    private static void testUpdateDetails() {
        Incident incident = sampleIncident();
        checkRejected("updateDetails rejects one bad value", "Category must not be empty",
                () -> incident.updateDetails("New title", "New text", Severity.LOW, null));
        check("rejected update keeps title", "Suspicious email", incident.getTitle());
        check("rejected update keeps severity", Severity.HIGH, incident.getSeverity());

        incident.updateDetails(" New title ", "New text", Severity.LOW, IncidentCategory.MALWARE);
        check("updateDetails title", "New title", incident.getTitle());
        check("updateDetails description", "New text", incident.getDescription());
        check("updateDetails severity", Severity.LOW, incident.getSeverity());
        check("updateDetails category", IncidentCategory.MALWARE, incident.getCategory());
    }

    private static void testSurroundingSpacesAreRemoved() {
        Incident incident = sampleIncident();
        incident.setTitle("  Phishing campaign  ");
        check("spaces around title removed", "Phishing campaign", incident.getTitle());
    }

    private static void testConstructorRejectsInvalidData() {
        checkRejected("constructor rejects null id", "ID must not be empty",
                () -> new Incident(null, "T", "D", Severity.LOW, IncidentCategory.MALWARE, REPORTER, REPORTED));
        checkRejected("constructor rejects empty title", "Title must not be empty",
                () -> new Incident("INC-1", "", "D", Severity.LOW, IncidentCategory.MALWARE, REPORTER, REPORTED));
        checkRejected("constructor rejects blank description", "Description must not be empty",
                () -> new Incident("INC-1", "T", "   ", Severity.LOW, IncidentCategory.MALWARE, REPORTER, REPORTED));
        checkRejected("constructor rejects null severity", "Severity must not be empty",
                () -> new Incident("INC-1", "T", "D", null, IncidentCategory.MALWARE, REPORTER, REPORTED));
        checkRejected("constructor rejects null category", "Category must not be empty",
                () -> new Incident("INC-1", "T", "D", Severity.LOW, null, REPORTER, REPORTED));
        checkRejected("constructor rejects null date", "Reported date must not be empty",
                () -> new Incident("INC-1", "T", "D", Severity.LOW, IncidentCategory.MALWARE, REPORTER, null));
        checkRejected("constructor rejects null reporter", "Reporter must not be empty",
                () -> new Incident("INC-1", "T", "D", Severity.LOW, IncidentCategory.MALWARE, null, REPORTED));
    }

    private static void testSettersRejectInvalidData() {
        Incident incident = sampleIncident();
        checkRejected("setTitle rejects blank", "Title must not be empty", () -> incident.setTitle("  "));
        checkRejected("setDescription rejects null", "Description must not be empty", () -> incident.setDescription(null));
        checkRejected("setSeverity rejects null", "Severity must not be empty", () -> incident.setSeverity(null));
        checkRejected("setCategory rejects null", "Category must not be empty", () -> incident.setCategory(null));
        checkRejected("changeStatus rejects null", "Status must not be empty", () -> incident.changeStatus(null));
        checkRejected("assignTo rejects null", "Analyst must not be empty", () -> incident.assignTo(null));
        check("rejected title leaves old title", "Suspicious email", incident.getTitle());
    }

    private static void testAssignment() {
        Incident incident = sampleIncident();
        check("new incident is unassigned", false, incident.isAssigned());
        incident.assignTo(ANALYST);
        check("assignTo marks as assigned", true, incident.isAssigned());
        check("assignTo stores the analyst", ANALYST, incident.getAssignedAnalyst());

        Analyst other = new Analyst("AN-002", "Robin Maier", "robin.maier@example.com", "Networks");
        incident.assignTo(other);
        check("assignTo replaces the analyst", other, incident.getAssignedAnalyst());
    }

    private static void testStatusWorkflow() {
        Incident incident = sampleIncident();
        incident.changeStatus(IncidentStatus.IN_PROGRESS);
        check("OPEN to IN_PROGRESS", IncidentStatus.IN_PROGRESS, incident.getStatus());
        incident.changeStatus(IncidentStatus.RESOLVED);
        check("IN_PROGRESS to RESOLVED", IncidentStatus.RESOLVED, incident.getStatus());
        incident.changeStatus(IncidentStatus.IN_PROGRESS);
        check("RESOLVED back to IN_PROGRESS", IncidentStatus.IN_PROGRESS, incident.getStatus());
        incident.changeStatus(IncidentStatus.RESOLVED);
        incident.changeStatus(IncidentStatus.CLOSED);
        check("RESOLVED to CLOSED", IncidentStatus.CLOSED, incident.getStatus());
    }

    private static void testForbiddenStatusChange() {
        Incident incident = sampleIncident();
        checkRejected("OPEN to CLOSED is forbidden", InvalidStatusTransitionException.class,
                "Cannot change status from OPEN to CLOSED",
                () -> incident.changeStatus(IncidentStatus.CLOSED));
        check("forbidden change keeps old status", IncidentStatus.OPEN, incident.getStatus());
    }

    private static void testClosedIncidentIsReadOnly() {
        Incident incident = sampleIncident();
        incident.assignTo(ANALYST);
        incident.addAffectedAsset(SERVER);
        incident.addLog(REPORTED, "Alex Weber", "Link blocked");
        incident.changeStatus(IncidentStatus.IN_PROGRESS);
        incident.changeStatus(IncidentStatus.RESOLVED);
        check("resolved incident is not closed", false, incident.isClosed());
        incident.setTitle("Phishing email");
        check("resolved incident can still be changed", "Phishing email", incident.getTitle());
        incident.changeStatus(IncidentStatus.CLOSED);
        check("isClosed", true, incident.isClosed());

        String before = incident.toString();
        checkClosed("setTitle", () -> incident.setTitle("New"));
        checkClosed("setDescription", () -> incident.setDescription("New"));
        checkClosed("setSeverity", () -> incident.setSeverity(Severity.LOW));
        checkClosed("setCategory", () -> incident.setCategory(IncidentCategory.MALWARE));
        checkClosed("updateDetails",
                () -> incident.updateDetails("New", "New", Severity.LOW, IncidentCategory.MALWARE));
        checkClosed("assignTo", () -> incident.assignTo(ANALYST));
        checkClosed("addAffectedAsset", () -> incident.addAffectedAsset(FIREWALL));
        checkClosed("removeAffectedAsset", () -> incident.removeAffectedAsset(SERVER));
        checkClosed("addLog", () -> incident.addLog("Alex Weber", "New"));
        check("closed incident keeps its data", before, incident.toString());
        check("closed incident keeps its description", "Employee received a fake login link",
                incident.getDescription());
        check("closed incident keeps its assets", List.of(SERVER), incident.getAffectedAssets());
        check("closed incident keeps its notes", 1, incident.getLogs().size());
        checkRejected("closed incident cannot be reopened", InvalidStatusTransitionException.class,
                "Cannot change status from CLOSED to IN_PROGRESS",
                () -> incident.changeStatus(IncidentStatus.IN_PROGRESS));
    }

    private static void checkClosed(String method, Runnable change) {
        checkRejected("closed incident rejects " + method, IllegalStateException.class,
                "INC-001 is closed and cannot be changed", change);
    }

    private static void testAffectedAssets() {
        Incident incident = sampleIncident();
        check("new incident has no assets", List.of(), incident.getAffectedAssets());
        incident.addAffectedAsset(WORKSTATION);
        incident.addAffectedAsset(SERVER);
        check("assets kept in order added", List.of(WORKSTATION, SERVER), incident.getAffectedAssets());
        checkRejected("same asset twice", "Asset AS-001 is already linked to this incident",
                () -> incident.addAffectedAsset(SERVER));
        checkRejected("null asset", "Asset must not be empty", () -> incident.addAffectedAsset(null));
        checkRejected("returned list is read-only", UnsupportedOperationException.class, null,
                () -> incident.getAffectedAssets().add(FIREWALL));
        check("rejected changes keep the list", List.of(WORKSTATION, SERVER), incident.getAffectedAssets());
        incident.removeAffectedAsset(WORKSTATION);
        check("removeAffectedAsset", List.of(SERVER), incident.getAffectedAssets());
    }

    private static void testRiskScore() {
        Incident incident = sampleIncident();
        check("risk HIGH without assets", 3, incident.calculateRiskScore());
        incident.addAffectedAsset(WORKSTATION);
        check("risk HIGH with workstation", 3, incident.calculateRiskScore());
        incident.addAffectedAsset(FIREWALL);
        check("risk HIGH with network device", 6, incident.calculateRiskScore());
        incident.addAffectedAsset(SERVER);
        check("risk HIGH with server", 9, incident.calculateRiskScore());
        incident.setSeverity(Severity.CRITICAL);
        check("risk follows severity, maximum", 12, incident.calculateRiskScore());
        incident.removeAffectedAsset(SERVER);
        check("risk follows removed asset", 8, incident.calculateRiskScore());
        incident.removeAffectedAsset(FIREWALL);
        incident.setSeverity(Severity.LOW);
        check("risk minimum", 1, incident.calculateRiskScore());

        Incident serverFirst = sampleIncident();
        serverFirst.addAffectedAsset(SERVER);
        serverFirst.addAffectedAsset(WORKSTATION);
        check("highest weight counts, not the last one", 9, serverFirst.calculateRiskScore());
    }

    private static void testEnumIntegration() {
        check("severity weight reachable through incident", 3, sampleIncident().getSeverity().getWeight());
    }

    private static void testToString() {
        Incident incident = sampleIncident();
        check("toString without analyst",
                "Incident INC-001: Suspicious email [PHISHING, HIGH, OPEN]"
                        + " reported 2026-12-16 09:30 by Sam Klein, unassigned",
                incident.toString());
        incident.assignTo(ANALYST);
        check("toString with analyst",
                "Incident INC-001: Suspicious email [PHISHING, HIGH, OPEN]"
                        + " reported 2026-12-16 09:30 by Sam Klein, assigned to Alex Weber",
                incident.toString());
    }
}
