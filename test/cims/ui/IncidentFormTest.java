package cims.ui;

import static cims.Checks.check;
import static cims.Checks.checkRejected;

import cims.Checks;
import cims.enums.IncidentCategory;
import cims.enums.Severity;
import cims.model.Incident;
import cims.model.Reporter;
import cims.repository.InMemoryRepository;
import cims.service.IncidentService;

import javax.swing.JComboBox;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.util.List;

/** Checks the incident form without opening a window. Run main() to execute every check. */
public class IncidentFormTest {
    private static final Reporter SAM = new Reporter("RE-001", "Sam Klein", "sam.klein@example.com", "Finance");
    private static final Reporter OTHER_SAM = new Reporter("RE-002", "Sam Klein", "sam2@example.com", "Sales");

    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            testReport();
            testEdit();
        });
        Checks.finish();
    }

    private static void testReport() {
        IncidentService incidents = new IncidentService(new InMemoryRepository<>());
        IncidentForm form = new IncidentForm(List.of(SAM, OTHER_SAM));
        checkRejected("empty form", "Title must not be empty", () -> form.reportTo(incidents));

        fill(form, "Virus found", "On one laptop");
        checkRejected("no severity chosen", "Severity must not be empty", () -> form.reportTo(incidents));
        check("nothing is stored after errors", 0, incidents.getAllIncidents().size());

        box(form, 0).setSelectedIndex(3);
        box(form, 1).setSelectedIndex(2);
        box(form, 2).setSelectedIndex(2);
        Incident incident = form.reportTo(incidents);
        check("title", "Virus found", incident.getTitle());
        check("description", "On one laptop", incident.getDescription());
        check("severity", Severity.HIGH, incident.getSeverity());
        check("category", IncidentCategory.MALWARE, incident.getCategory());
        check("right reporter although both have the same name", true, incident.getReportedBy() == OTHER_SAM);
        check("incident is stored", List.of(incident), incidents.getAllIncidents());
    }

    private static void testEdit() {
        IncidentService incidents = new IncidentService(new InMemoryRepository<>());
        Incident incident = incidents.reportIncident("Virus found", "On one laptop",
                Severity.LOW, IncidentCategory.DATA_BREACH, SAM);
        IncidentForm form = new IncidentForm(incident);
        check("form shows title", "Virus found", titleField(form).getText());
        check("form shows severity", "Low", box(form, 0).getSelectedItem());
        check("form shows category", "Data breach", box(form, 1).getSelectedItem());
        check("form shows reporter", "RE-001: Sam Klein", box(form, 2).getSelectedItem());
        check("reporter cannot be changed", false, box(form, 2).isEnabled());

        fill(form, " ", "New text");
        checkRejected("blank title", "Title must not be empty", () -> form.applyTo(incident));
        check("incident is unchanged after an error", "On one laptop", incident.getDescription());

        fill(form, "Two viruses found", "New text");
        box(form, 0).setSelectedIndex(4);
        form.applyTo(incident);
        check("title is changed", "Two viruses found", incident.getTitle());
        check("description is changed", "New text", incident.getDescription());
        check("severity is changed", Severity.CRITICAL, incident.getSeverity());
        check("category is kept", IncidentCategory.DATA_BREACH, incident.getCategory());
    }

    private static void fill(IncidentForm form, String title, String description) {
        titleField(form).setText(title);
        ComponentFinder.find(form, JTextArea.class).get(0).setText(description);
    }

    private static JTextField titleField(IncidentForm form) {
        return ComponentFinder.find(form, JTextField.class).get(0);
    }

    /** 0 = severity, 1 = category, 2 = reporter. */
    private static JComboBox<?> box(IncidentForm form, int index) {
        return ComponentFinder.find(form, JComboBox.class).get(index);
    }
}
