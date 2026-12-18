package cims.ui;

import cims.enums.IncidentStatus;
import cims.enums.Severity;
import cims.model.Incident;
import cims.service.AssetService;
import cims.service.IncidentService;
import cims.service.PersonService;
import cims.util.DateTimeDisplay;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;

/** Lists the incidents, with search and filters, and lets the user report, open, edit and delete them. */
public class IncidentPanel extends JPanel {
    private final IncidentService incidentService;
    private final AssetService assetService;
    private final PersonService personService;

    private final JTextField searchField = new JTextField(16);
    private final ChoiceBox<Severity> severityBox =
            new ChoiceBox<>("All severities", List.of(Severity.values()), DisplayText::of);
    private final ChoiceBox<IncidentStatus> statusBox =
            new ChoiceBox<>("All statuses", List.of(IncidentStatus.values()), DisplayText::of);
    private final ReadOnlyTable table =
            new ReadOnlyTable("ID", "Title", "Severity", "Category", "Status", "Risk", "Analyst", "Reported");
    private final JLabel countLabel = new JLabel();

    /** The incidents in the table, in the same order as its rows. */
    private List<Incident> shownIncidents = List.of();

    public IncidentPanel(IncidentService incidentService, AssetService assetService,
                         PersonService personService) {
        super(new BorderLayout(8, 8));
        this.incidentService = incidentService;
        this.assetService = assetService;
        this.personService = personService;

        table.getColumnModel().getColumn(1).setPreferredWidth(170);
        table.getColumnModel().getColumn(3).setPreferredWidth(120);
        table.getColumnModel().getColumn(5).setPreferredWidth(35);
        table.getColumnModel().getColumn(7).setPreferredWidth(105);

        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        add(createFilterBar(), BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(createButtonBar(), BorderLayout.SOUTH);
        refresh();
    }

    /** Fills the table with the incidents that match the filters and keeps the selection if possible. */
    public void refresh() {
        Incident selected = getSelectedIncident();
        shownIncidents = incidentService.findIncidents(
                searchField.getText(), severityBox.getChoice(), statusBox.getChoice());
        table.clear();
        for (Incident incident : shownIncidents) {
            table.addRow(
                    incident.getId(),
                    incident.getTitle(),
                    DisplayText.of(incident.getSeverity()),
                    DisplayText.of(incident.getCategory()),
                    DisplayText.of(incident.getStatus()),
                    incident.calculateRiskScore(),
                    DisplayText.analystOf(incident),
                    DateTimeDisplay.format(incident.getReportedAt()));
        }
        select(selected);
        countLabel.setText(shownIncidents.size() + " of "
                + incidentService.getAllIncidents().size() + " incidents shown");
    }

    private JPanel createFilterBar() {
        JButton searchButton = new JButton("Search");
        JButton clearButton = new JButton("Clear");
        searchField.addActionListener(event -> refresh());
        searchButton.addActionListener(event -> refresh());
        severityBox.addActionListener(event -> refresh());
        statusBox.addActionListener(event -> refresh());
        clearButton.addActionListener(event -> clearFilters());

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        bar.add(searchField);
        bar.add(searchButton);
        bar.add(severityBox);
        bar.add(statusBox);
        bar.add(clearButton);
        return bar;
    }

    private JPanel createButtonBar() {
        JButton reportButton = new JButton("Report incident...");
        JButton detailsButton = new JButton("Details...");
        JButton editButton = new JButton("Edit...");
        JButton deleteButton = new JButton("Delete...");
        reportButton.addActionListener(event -> reportIncident());
        detailsButton.addActionListener(event -> showDetails());
        editButton.addActionListener(event -> editIncident());
        deleteButton.addActionListener(event -> deleteIncident());
        table.enableWithSelection(detailsButton, deleteButton);
        editButton.setEnabled(false);
        table.getSelectionModel().addListSelectionListener(event -> {
            Incident selected = getSelectedIncident();
            editButton.setEnabled(selected != null && !selected.isClosed());
        });

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        bar.add(reportButton);
        bar.add(detailsButton);
        bar.add(editButton);
        bar.add(deleteButton);
        bar.add(countLabel);
        return bar;
    }

    private void clearFilters() {
        searchField.setText("");
        severityBox.setChoice(null);
        statusBox.setChoice(null);
        refresh();
    }

    private void reportIncident() {
        IncidentForm form = new IncidentForm(personService.getAllReporters());
        if (FormDialog.show(this, form, "Report incident", () -> form.reportTo(incidentService))) {
            clearFilters();
            select(shownIncidents.get(shownIncidents.size() - 1));
        }
    }

    private void showDetails() {
        Incident incident = getSelectedIncident();
        IncidentDetailsPanel details = new IncidentDetailsPanel(
                incident, personService.getAllAnalysts(), assetService.getAllAssets());
        JOptionPane.showOptionDialog(this, details, "Incident details", JOptionPane.DEFAULT_OPTION,
                JOptionPane.PLAIN_MESSAGE, null, new Object[] {"Close"}, null);
        refresh();
    }

    private void editIncident() {
        Incident incident = getSelectedIncident();
        IncidentForm form = new IncidentForm(incident);
        if (FormDialog.show(this, form, "Edit " + incident.getId(), () -> form.applyTo(incident))) {
            refresh();
        }
    }

    private void deleteIncident() {
        Incident incident = getSelectedIncident();
        if (DeleteDialog.show(this, incident.getId() + " (" + incident.getTitle() + ")",
                () -> incidentService.deleteIncident(incident.getId()))) {
            refresh();
        }
    }

    /** Returns the incident of the selected row, or null if no row is selected. */
    private Incident getSelectedIncident() {
        int row = table.getSelectedRow();
        return row == -1 ? null : shownIncidents.get(row);
    }

    private void select(Incident incident) {
        int row = incident == null ? -1 : shownIncidents.indexOf(incident);
        if (row != -1) {
            table.selectRow(row);
        }
    }
}
