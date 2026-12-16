package cims.ui;

import cims.model.Incident;
import cims.service.IncidentService;
import cims.service.ReportService;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;
import java.util.Map;

/** Shows the most important numbers and the most dangerous unresolved incidents, and saves the report. */
public class DashboardPanel extends JPanel {
    private static final int RISKS_SHOWN = 10;
    private static final int GAP = 12;

    private final IncidentService incidentService;
    private final ReportService reportService;

    public DashboardPanel(IncidentService incidentService, ReportService reportService) {
        super(new BorderLayout(GAP, GAP));
        this.incidentService = incidentService;
        this.reportService = reportService;
        setBorder(BorderFactory.createEmptyBorder(GAP, GAP, GAP, GAP));
        refresh();
    }

    /** Builds the content again from the current data. */
    public void refresh() {
        List<Incident> incidents = incidentService.getAllIncidents();
        List<Incident> risks = reportService.getHighestRisks(RISKS_SHOWN);
        int highestScore = risks.isEmpty() ? 0 : risks.get(0).calculateRiskScore();

        JPanel numbers = new JPanel(new GridLayout(1, 3, GAP, GAP));
        numbers.add(createNumber("Total incidents", incidents.size()));
        numbers.add(createNumber("Unresolved incidents", IncidentService.countUnresolved(incidents)));
        numbers.add(createNumber("Highest risk score", highestScore));

        JPanel counts = new JPanel(new GridLayout(1, 2, GAP, GAP));
        counts.add(createCounts("Incidents by severity", reportService.countBySeverity(), incidents.size()));
        counts.add(createCounts("Incidents by status", reportService.countByStatus(), incidents.size()));

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(numbers);
        top.add(counts);

        removeAll();
        add(top, BorderLayout.NORTH);
        add(createRiskTable(risks), BorderLayout.CENTER);
        add(createButtonBar(), BorderLayout.SOUTH);
        revalidate();
        repaint();
    }

    private JPanel createButtonBar() {
        JButton saveButton = new JButton("Save report...");
        saveButton.addActionListener(event -> ReportDialog.show(this, reportService));

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        bar.add(saveButton);
        return bar;
    }

    private static JPanel createNumber(String title, int number) {
        JLabel label = new JLabel(String.valueOf(number), SwingConstants.CENTER);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 32f));

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder(title));
        panel.add(label);
        return panel;
    }

    /** Creates one row per enum value: name, bar and number. */
    private static JPanel createCounts(String title, Map<? extends Enum<?>, Integer> counts, int total) {
        JPanel panel = new JPanel(new GridLayout(0, 1, 0, 4));
        panel.setBorder(BorderFactory.createTitledBorder(title));
        counts.forEach((value, count) -> {
            JProgressBar bar = new JProgressBar(0, Math.max(total, 1));
            bar.setValue(count);

            JPanel row = new JPanel(new GridLayout(1, 3, GAP, 0));
            row.add(new JLabel(DisplayText.of(value)));
            row.add(bar);
            row.add(new JLabel(String.valueOf(count)));
            panel.add(row);
        });
        return panel;
    }

    private static JScrollPane createRiskTable(List<Incident> risks) {
        ReadOnlyTable table = new ReadOnlyTable("Risk", "ID", "Title", "Severity", "Status", "Analyst");
        for (Incident incident : risks) {
            table.addRow(
                    incident.calculateRiskScore(),
                    incident.getId(),
                    incident.getTitle(),
                    DisplayText.of(incident.getSeverity()),
                    DisplayText.of(incident.getStatus()),
                    DisplayText.analystOf(incident));
        }

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Highest risks (unresolved)"));
        return scrollPane;
    }
}
