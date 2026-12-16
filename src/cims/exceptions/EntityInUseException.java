package cims.exceptions;

/** Thrown when something cannot be deleted because incidents that are not closed still need it. */
public class EntityInUseException extends RuntimeException {

    public EntityInUseException(String name, int notClosedIncidents) {
        super(name + " cannot be deleted. Incidents not closed: " + notClosedIncidents);
    }
}
