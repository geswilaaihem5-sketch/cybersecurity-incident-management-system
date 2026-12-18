package cims.model;

import cims.enums.IncidentCategory;
import cims.enums.IncidentStatus;
import cims.enums.Severity;
import cims.exceptions.InvalidStatusTransitionException;
import cims.util.DateTimeDisplay;
import cims.util.InputValidator;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * A single cybersecurity incident reported in the organisation.
 * An Incident object can never hold a missing or blank required value.
 * After it is closed, it is a record of what happened and cannot be changed.
 */
public class Incident implements Identifiable {
    private final String id;
    private final Reporter reportedBy;
    private final LocalDateTime reportedAt;
    private final List<Asset> affectedAssets = new ArrayList<>();
    private final List<InvestigationLog> logs = new ArrayList<>();
    private String title;
    private String description;
    private Severity severity;
    private IncidentCategory category;
    private IncidentStatus status;
    private Analyst assignedAnalyst;

    /** Creates a new incident. Every incident starts OPEN and without an analyst. */
    public Incident(String id, String title, String description,
                    Severity severity, IncidentCategory category,
                    Reporter reportedBy, LocalDateTime reportedAt) {
        this.id = InputValidator.requireText(id, "ID");
        this.title = InputValidator.requireText(title, "Title");
        this.description = InputValidator.requireText(description, "Description");
        InputValidator.requirePresent(severity, "Severity");
        InputValidator.requirePresent(category, "Category");
        InputValidator.requirePresent(reportedBy, "Reporter");
        InputValidator.requirePresent(reportedAt, "Reported date");
        this.severity = severity;
        this.category = category;
        this.reportedBy = reportedBy;
        this.reportedAt = reportedAt;
        this.status = IncidentStatus.OPEN;
    }

    @Override
    public String getId() {
        return id;
    }

    public Reporter getReportedBy() {
        return reportedBy;
    }

    public LocalDateTime getReportedAt() {
        return reportedAt;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        requireNotClosed();
        this.title = InputValidator.requireText(title, "Title");
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        requireNotClosed();
        this.description = InputValidator.requireText(description, "Description");
    }

    public Severity getSeverity() {
        return severity;
    }

    public void setSeverity(Severity severity) {
        requireNotClosed();
        InputValidator.requirePresent(severity, "Severity");
        this.severity = severity;
    }

    public IncidentCategory getCategory() {
        return category;
    }

    public void setCategory(IncidentCategory category) {
        requireNotClosed();
        InputValidator.requirePresent(category, "Category");
        this.category = category;
    }

    /** Changes all editable details at once. If any value is invalid, nothing is changed. */
    public void updateDetails(String title, String description, Severity severity, IncidentCategory category) {
        requireNotClosed();
        String newTitle = InputValidator.requireText(title, "Title");
        String newDescription = InputValidator.requireText(description, "Description");
        InputValidator.requirePresent(severity, "Severity");
        InputValidator.requirePresent(category, "Category");
        this.title = newTitle;
        this.description = newDescription;
        this.severity = severity;
        this.category = category;
    }

    public IncidentStatus getStatus() {
        return status;
    }

    public boolean isClosed() {
        return status == IncidentStatus.CLOSED;
    }

    /** Throws if this incident is closed. Every method that changes it, except changeStatus, calls this first. */
    private void requireNotClosed() {
        if (isClosed()) {
            throw new IllegalStateException(id + " is closed and cannot be changed");
        }
    }

    /** Moves the incident to the next status, or throws if the workflow forbids that change. */
    public void changeStatus(IncidentStatus next) {
        InputValidator.requirePresent(next, "Status");
        if (!status.canTransitionTo(next)) {
            throw new InvalidStatusTransitionException(status, next);
        }
        status = next;
    }

    /** Returns the analyst working on this incident, or null if nobody is assigned yet. */
    public Analyst getAssignedAnalyst() {
        return assignedAnalyst;
    }

    public boolean isAssigned() {
        return assignedAnalyst != null;
    }

    /** Gives the incident to an analyst, replacing the previous one if there was one. */
    public void assignTo(Analyst analyst) {
        requireNotClosed();
        InputValidator.requirePresent(analyst, "Analyst");
        this.assignedAnalyst = analyst;
    }

    /** Returns a read-only copy, so the real list can only be changed through this class. */
    public List<Asset> getAffectedAssets() {
        return List.copyOf(affectedAssets);
    }

    public void addAffectedAsset(Asset asset) {
        requireNotClosed();
        InputValidator.requirePresent(asset, "Asset");
        if (affectedAssets.contains(asset)) {
            throw new IllegalArgumentException("Asset " + asset.getId() + " is already linked to this incident");
        }
        affectedAssets.add(asset);
    }

    public void removeAffectedAsset(Asset asset) {
        requireNotClosed();
        affectedAssets.remove(asset);
    }

    /** Returns a read-only copy of the investigation notes, in the order they were added. */
    public List<InvestigationLog> getLogs() {
        return List.copyOf(logs);
    }

    /** Adds a note with the current date and time. */
    public void addLog(String authorName, String note) {
        addLog(LocalDateTime.now(), authorName, note);
    }

    /** Adds a note with a given date and time, for example for sample data. */
    public void addLog(LocalDateTime timestamp, String authorName, String note) {
        requireNotClosed();
        logs.add(new InvestigationLog(timestamp, authorName, note));
    }

    /** Severity weight times the highest asset weight, from 1 to 12. Without assets the asset weight is 1. */
    public int calculateRiskScore() {
        int highestWeight = 1;
        for (Asset asset : affectedAssets) {
            highestWeight = Math.max(highestWeight, asset.getCriticalityWeight());
        }
        return severity.getWeight() * highestWeight;
    }

    @Override
    public String toString() {
        String assignment = isAssigned() ? "assigned to " + assignedAnalyst.getFullName() : "unassigned";
        return "Incident " + id + ": " + title
                + " [" + category + ", " + severity + ", " + status + "]"
                + " reported " + DateTimeDisplay.format(reportedAt)
                + " by " + reportedBy.getFullName() + ", " + assignment;
    }
}
