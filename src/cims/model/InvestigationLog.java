package cims.model;

import cims.util.DateTimeDisplay;
import cims.util.InputValidator;

import java.time.LocalDateTime;

/**
 * One note in the investigation of an incident.
 * A log entry is evidence, so it cannot be changed after it was written.
 */
public class InvestigationLog {
    private final LocalDateTime timestamp;
    private final String authorName;
    private final String note;

    /** Not public: log entries are created only through Incident.addLog. */
    InvestigationLog(LocalDateTime timestamp, String authorName, String note) {
        InputValidator.requirePresent(timestamp, "Timestamp");
        this.timestamp = timestamp;
        this.authorName = InputValidator.requireText(authorName, "Author");
        this.note = InputValidator.requireText(note, "Note");
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public String getAuthorName() {
        return authorName;
    }

    public String getNote() {
        return note;
    }

    @Override
    public String toString() {
        return DateTimeDisplay.format(timestamp) + " " + authorName + ": " + note;
    }
}
