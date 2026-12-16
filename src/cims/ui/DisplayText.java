package cims.ui;

import cims.model.Asset;
import cims.model.Incident;
import cims.model.Person;

import java.util.Locale;

/** Creates the texts shown on the screens. */
public final class DisplayText {

    private DisplayText() {
        // Only static methods, so no object is ever needed.
    }

    /** Turns an enum value into readable text, for example IN_PROGRESS into "In progress". */
    public static String of(Enum<?> value) {
        String text = value.name().replace('_', ' ');
        return text.charAt(0) + text.substring(1).toLowerCase(Locale.ROOT);
    }

    public static String analystOf(Incident incident) {
        return incident.isAssigned() ? incident.getAssignedAnalyst().getFullName() : "Unassigned";
    }

    /** Returns id and name, because two people can have the same name. */
    public static String withId(Person person) {
        return person.getId() + ": " + person.getFullName();
    }

    public static String withId(Asset asset) {
        return asset.getId() + ": " + asset.getName();
    }
}
