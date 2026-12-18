package cims.service;

import cims.exceptions.EntityInUseException;
import cims.exceptions.EntityNotFoundException;
import cims.model.Analyst;
import cims.model.Reporter;
import cims.repository.Repository;
import cims.util.IdGenerator;

import java.util.List;

/** Registers and finds analysts and reporters, and deletes analysts when that is safe. */
public class PersonService {
    private final Repository<Analyst> analysts;
    private final Repository<Reporter> reporters;
    private final IncidentService incidentService;
    private final IdGenerator analystIds = new IdGenerator("AN");
    private final IdGenerator reporterIds = new IdGenerator("RE");

    public PersonService(Repository<Analyst> analysts, Repository<Reporter> reporters,
                         IncidentService incidentService) {
        this.analysts = analysts;
        this.reporters = reporters;
        this.incidentService = incidentService;
    }

    public Analyst registerAnalyst(String fullName, String email, String specialisation) {
        Analyst analyst = new Analyst(analystIds.nextId(), fullName, email, specialisation);
        analysts.save(analyst);
        analystIds.markUsed();
        return analyst;
    }

    public Reporter registerReporter(String fullName, String email, String department) {
        Reporter reporter = new Reporter(reporterIds.nextId(), fullName, email, department);
        reporters.save(reporter);
        reporterIds.markUsed();
        return reporter;
    }

    /** Returns the analyst with this id, or throws if there is none. */
    public Analyst getAnalyst(String id) {
        return analysts.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Analyst", id));
    }

    /** Returns the reporter with this id, or throws if there is none. */
    public Reporter getReporter(String id) {
        return reporters.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Reporter", id));
    }

    public List<Analyst> getAllAnalysts() {
        return analysts.findAll();
    }

    public List<Reporter> getAllReporters() {
        return reporters.findAll();
    }

    public int getLastAnalystNumber() {
        return analystIds.getLastNumber();
    }

    /** Puts saved analysts back into the empty system. New ids continue after the given number. */
    public void restoreAnalysts(List<Analyst> savedAnalysts, int lastNumber) {
        savedAnalysts.forEach(analysts::save);
        analystIds.continueAfter(lastNumber);
    }

    public int getLastReporterNumber() {
        return reporterIds.getLastNumber();
    }

    /** Puts saved reporters back into the empty system. New ids continue after the given number. */
    public void restoreReporters(List<Reporter> savedReporters, int lastNumber) {
        savedReporters.forEach(reporters::save);
        reporterIds.continueAfter(lastNumber);
    }

    /** Deletes the analyst, or throws if incidents that are not closed are assigned to them. */
    public void deleteAnalyst(String id) {
        Analyst analyst = getAnalyst(id);
        int notClosed = IncidentService.countNotClosed(incidentService.getIncidentsAssignedTo(analyst));
        if (notClosed > 0) {
            throw new EntityInUseException(analyst.getFullName(), notClosed);
        }
        analysts.deleteById(id);
    }
}
