package cims.exceptions;

/** Thrown when something is requested by an id that is not stored. */
public class EntityNotFoundException extends RuntimeException {

    public EntityNotFoundException(String entityName, String id) {
        super(entityName + " " + id + " was not found");
    }
}
