package cims.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Shows dates and times in the same way everywhere, for example 2026-12-16 09:30. */
public final class DateTimeDisplay {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private DateTimeDisplay() {
        // Only static methods, so no object is ever needed.
    }

    public static String format(LocalDateTime dateTime) {
        return dateTime.format(FORMAT);
    }
}
