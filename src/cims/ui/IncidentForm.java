package cims.ui;

import cims.enums.IncidentCategory;
import cims.enums.Severity;
import cims.model.Incident;
import cims.model.Reporter;
import cims.service.IncidentService;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.List;

/** The input fields for reporting a new incident or editing an existing one. */
public class IncidentForm extends JPanel {
    private final JTextField titleField = new JTextField(25);
    private final JTextArea descriptionArea = new JTextArea(6, 40);
    private final ChoiceBox<Severity> severityBox =
            new ChoiceBox<>("Please choose", List.of(Severity.values()), DisplayText::of);
    private final ChoiceBox<IncidentCategory> categoryBox =
            new ChoiceBox<>("Please choose", List.of(IncidentCategory.values()), DisplayText::of);
    private final ChoiceBox<Reporter> reporterBox;

    /** Creates an empty form for a new incident. */
    public IncidentForm(List<Reporter> reporters) {
        super(new BorderLayout(0, 8));
        reporterBox = new ChoiceBox<>("Please choose", reporters, DisplayText::withId);

        JPanel fields = new JPanel(new GridLayout(0, 2, 8, 8));
        addField(fields, "Title", titleField);
        addField(fields, "Severity", severityBox);
        addField(fields, "Category", categoryBox);
        addField(fields, "Reported by", reporterBox);

        descriptionArea.setFont(titleField.getFont());
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        JScrollPane description = new JScrollPane(descriptionArea);
        description.setBorder(BorderFactory.createTitledBorder("Description"));

        add(fields, BorderLayout.NORTH);
        add(description, BorderLayout.CENTER);
    }

    /** Creates a form filled with an existing incident. The reporter cannot be changed. */
    public IncidentForm(Incident incident) {
        this(List.of(incident.getReportedBy()));
        titleField.setText(incident.getTitle());
        descriptionArea.setText(incident.getDescription());
        severityBox.setChoice(incident.getSeverity());
        categoryBox.setChoice(incident.getCategory());
        reporterBox.setChoice(incident.getReportedBy());
        reporterBox.setEnabled(false);
    }

    /** Reports a new incident with the entered values, or throws if a value is invalid. */
    public Incident reportTo(IncidentService incidentService) {
        return incidentService.reportIncident(titleField.getText(), descriptionArea.getText(),
                severityBox.getChoice(), categoryBox.getChoice(), reporterBox.getChoice());
    }

    /** Copies the entered values into the incident, or throws if a value is invalid. */
    public void applyTo(Incident incident) {
        incident.updateDetails(titleField.getText(), descriptionArea.getText(),
                severityBox.getChoice(), categoryBox.getChoice());
    }

    private static void addField(JPanel panel, String name, JComponent field) {
        panel.add(new JLabel(name));
        panel.add(field);
    }
}
