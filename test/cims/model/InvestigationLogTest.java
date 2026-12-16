package cims.model;

import static cims.Checks.check;
import static cims.Checks.checkRejected;

import cims.Checks;
import cims.enums.IncidentCategory;
import cims.enums.Severity;

import java.time.LocalDateTime;
import java.util.List;

/** Checks InvestigationLog and how Incident manages its entries. Run main() to execute every check. */
public class InvestigationLogTest {
    private static final LocalDateTime NINE = LocalDateTime.of(2026, 12, 16, 9, 0);
    private static final LocalDateTime TEN = LocalDateTime.of(2026, 12, 16, 10, 0);

    public static void main(String[] args) {
        testLogEntry();
        testIncidentKeepsLogs();
        testLogWithCurrentTime();
        testInvalidLogsAreRejected();
        testLogsBelongToOneIncident();
        Checks.finish();
    }

    private static Incident sampleIncident() {
        Reporter reporter = new Reporter("RE-001", "Sam Klein", "sam.klein@example.com", "Finance");
        return new Incident("INC-001", "Suspicious email", "Employee received a fake login link",
                Severity.HIGH, IncidentCategory.PHISHING, reporter, NINE);
    }

    private static void testLogEntry() {
        InvestigationLog log = new InvestigationLog(NINE, "Alex Weber", "  Link blocked  ");
        check("log timestamp", NINE, log.getTimestamp());
        check("log author", "Alex Weber", log.getAuthorName());
        check("log note without spaces", "Link blocked", log.getNote());
        check("log toString", "2026-12-16 09:00 Alex Weber: Link blocked", log.toString());
    }

    private static void testIncidentKeepsLogs() {
        Incident incident = sampleIncident();
        check("new incident has no logs", List.of(), incident.getLogs());
        incident.addLog(NINE, "Alex Weber", "Link blocked");
        incident.addLog(TEN, "Alex Weber", "Password reset");
        check("number of logs", 2, incident.getLogs().size());
        check("first log comes first", "Link blocked", incident.getLogs().get(0).getNote());
        check("second log comes second", "Password reset", incident.getLogs().get(1).getNote());
        checkRejected("returned list is read-only", UnsupportedOperationException.class, null,
                () -> incident.getLogs().clear());
        check("logs still there", 2, incident.getLogs().size());
    }

    private static void testLogWithCurrentTime() {
        Incident incident = sampleIncident();
        LocalDateTime before = LocalDateTime.now();
        incident.addLog("Alex Weber", "Link blocked");
        LocalDateTime after = LocalDateTime.now();
        LocalDateTime logged = incident.getLogs().get(0).getTimestamp();
        check("short addLog uses the current time", true, !logged.isBefore(before) && !logged.isAfter(after));
        check("short addLog stores author", "Alex Weber", incident.getLogs().get(0).getAuthorName());
        check("short addLog stores note", "Link blocked", incident.getLogs().get(0).getNote());
    }

    private static void testInvalidLogsAreRejected() {
        Incident incident = sampleIncident();
        checkRejected("null timestamp", "Timestamp must not be empty", () -> incident.addLog(null, "Alex Weber", "N"));
        checkRejected("blank author", "Author must not be empty", () -> incident.addLog(" ", "N"));
        checkRejected("null note", "Note must not be empty", () -> incident.addLog("Alex Weber", null));
        check("rejected logs are not added", 0, incident.getLogs().size());
    }

    private static void testLogsBelongToOneIncident() {
        Incident first = sampleIncident();
        Incident second = sampleIncident();
        first.addLog(NINE, "Alex Weber", "Link blocked");
        check("other incident is not affected", 0, second.getLogs().size());
    }
}
