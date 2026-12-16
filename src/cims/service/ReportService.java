package cims.service;

import cims.enums.IncidentStatus;
import cims.enums.Severity;
import cims.model.Incident;
import cims.util.DateTimeDisplay;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Calculates statistics about all incidents and creates a text report. It never changes an incident. */
public class ReportService {
    private static final int INCIDENTS_IN_REPORT = 5;

    private final IncidentService incidentService;

    public ReportService(IncidentService incidentService) {
        this.incidentService = incidentService;
    }

    /** Returns the number of incidents for every severity, including those with none. */
    public Map<Severity, Integer> countBySeverity() {
        Map<Severity, Integer> counts = new EnumMap<>(Severity.class);
        for (Severity severity : Severity.values()) {
            counts.put(severity, 0);
        }
        for (Incident incident : incidentService.getAllIncidents()) {
            counts.put(incident.getSeverity(), counts.get(incident.getSeverity()) + 1);
        }
        return counts;
    }

    /** Returns the number of incidents for every status, including those with none. */
    public Map<IncidentStatus, Integer> countByStatus() {
        Map<IncidentStatus, Integer> counts = new EnumMap<>(IncidentStatus.class);
        for (IncidentStatus status : IncidentStatus.values()) {
            counts.put(status, 0);
        }
        for (Incident incident : incidentService.getAllIncidents()) {
            counts.put(incident.getStatus(), counts.get(incident.getStatus()) + 1);
        }
        return counts;
    }

    /** Returns the unresolved incidents with the highest risk scores, highest first. */
    public List<Incident> getHighestRisks(int limit) {
        return incidentService.getAllIncidents().stream()
                .filter(incident -> incident.getStatus().isUnresolved())
                .sorted(Comparator.comparingInt(Incident::calculateRiskScore).reversed())
                .limit(limit)
                .toList();
    }

    /** Creates the report as text. The given time is shown as the time of creation. */
    public String createReport(LocalDateTime createdAt) {
        List<Incident> incidents = incidentService.getAllIncidents();
        StringBuilder report = new StringBuilder();
        report.append("CYBERSECURITY INCIDENT REPORT\n");
        report.append("Created: ").append(DateTimeDisplay.format(createdAt)).append("\n\n");
        report.append("Total incidents: ").append(incidents.size()).append("\n");
        report.append("Unresolved incidents: ").append(IncidentService.countUnresolved(incidents)).append("\n");

        report.append("\nIncidents by severity\n");
        countBySeverity().forEach((severity, count) ->
                report.append("  ").append(severity).append(": ").append(count).append("\n"));

        report.append("\nIncidents by status\n");
        countByStatus().forEach((status, count) ->
                report.append("  ").append(status).append(": ").append(count).append("\n"));

        report.append("\nHighest risks (unresolved, at most ").append(INCIDENTS_IN_REPORT).append(")\n");
        List<Incident> highestRisks = getHighestRisks(INCIDENTS_IN_REPORT);
        if (highestRisks.isEmpty()) {
            report.append("  None\n");
        }
        for (Incident incident : highestRisks) {
            report.append("  Risk ").append(incident.calculateRiskScore()).append(": ")
                    .append(incident.getId()).append(" ").append(incident.getTitle()).append("\n");
        }
        return report.toString();
    }

    /** Writes the current report to a text file. An existing file is replaced. */
    public void exportReport(Path file) throws IOException {
        Files.writeString(file, createReport(LocalDateTime.now()));
    }
}
