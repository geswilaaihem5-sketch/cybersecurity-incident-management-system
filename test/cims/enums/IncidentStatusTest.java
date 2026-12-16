package cims.enums;

import static cims.Checks.check;

import cims.Checks;

import java.util.Set;

/** Checks every possible status change, allowed or not. Run main() to execute every check. */
public class IncidentStatusTest {
    private static final Set<String> ALLOWED = Set.of(
            "OPEN -> IN_PROGRESS",
            "IN_PROGRESS -> RESOLVED",
            "RESOLVED -> CLOSED",
            "RESOLVED -> IN_PROGRESS");

    public static void main(String[] args) {
        for (IncidentStatus from : IncidentStatus.values()) {
            for (IncidentStatus to : IncidentStatus.values()) {
                String change = from + " -> " + to;
                check(change, ALLOWED.contains(change), from.canTransitionTo(to));
            }
        }
        check("OPEN is unresolved", true, IncidentStatus.OPEN.isUnresolved());
        check("IN_PROGRESS is unresolved", true, IncidentStatus.IN_PROGRESS.isUnresolved());
        check("RESOLVED is not unresolved", false, IncidentStatus.RESOLVED.isUnresolved());
        check("CLOSED is not unresolved", false, IncidentStatus.CLOSED.isUnresolved());
        Checks.finish();
    }
}
