package cims.service;

import cims.enums.IncidentCategory;
import cims.enums.IncidentStatus;
import cims.enums.Severity;
import cims.exceptions.EntityNotFoundException;
import cims.model.Analyst;
import cims.model.Asset;
import cims.model.Incident;
import cims.model.Reporter;
import cims.repository.Repository;
import cims.util.IdGenerator;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

/** Creates, finds, filters and deletes incidents. */
public class IncidentService {
    private final Repository<Incident> incidents;
    private final IdGenerator idGenerator = new IdGenerator("INC");

    public IncidentService(Repository<Incident> incidents) {
        this.incidents = incidents;
    }

    /** Creates and stores a new incident with the next free id and the current time. */
    public Incident reportIncident(String title, String description, Severity severity,
                                   IncidentCategory category, Reporter reportedBy) {
        Incident incident = new Incident(idGenerator.nextId(), title, description,
                severity, category, reportedBy, LocalDateTime.now());
        incidents.save(incident);
        idGenerator.markUsed();
        return incident;
    }

    /** Returns the incident with this id, or throws if there is none. */
    public Incident getIncident(String id) {
        return incidents.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Incident", id));
    }

    public List<Incident> getAllIncidents() {
        return incidents.findAll();
    }

    /**
     * Returns the incidents that match every given filter.
     * A blank text, or null for any filter, means "do not filter by this".
     */
    public List<Incident> findIncidents(String text, Severity severity, IncidentStatus status) {
        return incidents.findAll().stream()
                .filter(incident -> containsText(incident, text))
                .filter(incident -> severity == null || incident.getSeverity() == severity)
                .filter(incident -> status == null || incident.getStatus() == status)
                .toList();
    }

    public List<Incident> getIncidentsAssignedTo(Analyst analyst) {
        return incidents.findAll().stream()
                .filter(incident -> incident.getAssignedAnalyst() == analyst)
                .toList();
    }

    public List<Incident> getIncidentsAffecting(Asset asset) {
        return incidents.findAll().stream()
                .filter(incident -> incident.getAffectedAssets().contains(asset))
                .toList();
    }

    /** Counts the incidents in this list that still need work. */
    public static int countUnresolved(List<Incident> incidents) {
        return (int) incidents.stream()
                .filter(incident -> incident.getStatus().isUnresolved())
                .count();
    }

    /** Counts the incidents in this list that are not closed. A resolved one still counts, as it can be reopened. */
    public static int countNotClosed(List<Incident> incidents) {
        return (int) incidents.stream()
                .filter(incident -> !incident.isClosed())
                .count();
    }

    public int getLastIncidentNumber() {
        return idGenerator.getLastNumber();
    }

    /** Puts saved incidents back into the empty system. New ids continue after the given number. */
    public void restoreIncidents(List<Incident> savedIncidents, int lastNumber) {
        savedIncidents.forEach(incidents::save);
        idGenerator.continueAfter(lastNumber);
    }

    /** Deletes the incident with this id, or throws if there is none. */
    public void deleteIncident(String id) {
        if (!incidents.deleteById(id)) {
            throw new EntityNotFoundException("Incident", id);
        }
    }

    /** Looks for the text in id, title and description, ignoring upper and lower case. */
    private static boolean containsText(Incident incident, String text) {
        if (text == null || text.isBlank()) {
            return true;
        }
        String wanted = text.trim().toLowerCase(Locale.ROOT);
        return incident.getId().toLowerCase(Locale.ROOT).contains(wanted)
                || incident.getTitle().toLowerCase(Locale.ROOT).contains(wanted)
                || incident.getDescription().toLowerCase(Locale.ROOT).contains(wanted);
    }
}
