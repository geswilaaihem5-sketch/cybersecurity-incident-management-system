package cims.exceptions;

import cims.enums.IncidentStatus;

/** Thrown when an incident is asked to make a status change that the workflow forbids. */
public class InvalidStatusTransitionException extends RuntimeException {

    public InvalidStatusTransitionException(IncidentStatus from, IncidentStatus to) {
        super("Cannot change status from " + from + " to " + to);
    }
}
