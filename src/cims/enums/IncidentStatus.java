package cims.enums;

/** The stage an incident has reached, and which stage may follow it. */
public enum IncidentStatus {
    OPEN,
    IN_PROGRESS,
    RESOLVED,
    CLOSED;

    /** Tells whether an incident may move from this status to the next one. */
    public boolean canTransitionTo(IncidentStatus next) {
        return switch (this) {
            case OPEN -> next == IN_PROGRESS;
            case IN_PROGRESS -> next == RESOLVED;
            case RESOLVED -> next == CLOSED || next == IN_PROGRESS;
            case CLOSED -> false;
        };
    }

    /** Tells whether an incident with this status still needs work. */
    public boolean isUnresolved() {
        return this == OPEN || this == IN_PROGRESS;
    }
}
