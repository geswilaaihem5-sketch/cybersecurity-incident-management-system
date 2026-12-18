package cims.ui;

import cims.enums.IncidentStatus;
import cims.model.Analyst;
import cims.model.Asset;
import cims.model.Incident;
import cims.model.InvestigationLog;
import cims.util.DateTimeDisplay;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

/** Shows one incident and lets the user work on it until it is closed: status, analyst, affected assets, notes. */
public class IncidentDetailsPanel extends JPanel {
    private static final Dimension TABLE_SIZE = new Dimension(620, 80);

    private final Incident incident;

    private final JLabel summaryLabel = new JLabel();
    private final JPanel statusBar = new JPanel(new FlowLayout(FlowLayout.LEFT));
    private final JLabel analystLabel = new JLabel();
    private final ChoiceBox<Analyst> analystBox;
    private final ReadOnlyTable assetTable = new ReadOnlyTable("ID", "Name", "IP address", "Type", "Criticality");
    private final ChoiceBox<Asset> assetBox;
    private final JTextArea noteArea = createTextArea(5);
    private final ChoiceBox<Analyst> authorBox;
    private final JTextField noteField = new JTextField(28);

    /** The boxes, fields and buttons that change the incident. They are hidden when it is closed. */
    private final List<JComponent> inputs = new ArrayList<>();

    public IncidentDetailsPanel(Incident incident, List<Analyst> analysts, List<Asset> assets) {
        this.incident = incident;
        analystBox = new ChoiceBox<>("Choose analyst", analysts, DisplayText::withId);
        assetBox = new ChoiceBox<>("Choose asset", assets, DisplayText::withId);
        authorBox = new ChoiceBox<>("Choose author", analysts, DisplayText::withId);
        authorBox.setChoice(incident.getAssignedAnalyst());

        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        add(createInformation());
        add(createSection("Status", statusBar));
        add(createAnalystSection());
        add(createAssetSection());
        add(createNoteSection());
        refresh();
    }

    /** Shows the current state of the incident. */
    private void refresh() {
        summaryLabel.setText("Severity: " + DisplayText.of(incident.getSeverity())
                + "   |   Category: " + DisplayText.of(incident.getCategory())
                + "   |   Risk score: " + incident.calculateRiskScore());
        analystLabel.setText("Assigned to: " + DisplayText.analystOf(incident));

        statusBar.removeAll();
        statusBar.add(new JLabel("Current status: " + DisplayText.of(incident.getStatus())));
        if (incident.isClosed()) {
            statusBar.add(new JLabel("This incident is closed and cannot be changed."));
        }
        for (IncidentStatus next : IncidentStatus.values()) {
            if (incident.getStatus().canTransitionTo(next)) {
                statusBar.add(createButton("Change to " + DisplayText.of(next), () -> incident.changeStatus(next)));
            }
        }

        assetTable.clear();
        for (Asset asset : incident.getAffectedAssets()) {
            assetTable.addRow(asset.getId(), asset.getName(), asset.getIpAddress(),
                    asset.getTypeDescription(), asset.getCriticalityWeight());
        }

        noteArea.setText("");
        for (InvestigationLog log : incident.getLogs()) {
            noteArea.append(log + "\n");
        }
        inputs.forEach(input -> input.setVisible(!incident.isClosed()));
        revalidate();
        repaint();
    }

    private JPanel createInformation() {
        JTextArea description = createTextArea(3);
        description.setText(incident.getDescription());
        description.setCaretPosition(0);

        JPanel labels = new JPanel(new GridLayout(0, 1, 0, 4));
        labels.add(new JLabel("Reported " + DateTimeDisplay.format(incident.getReportedAt())
                + " by " + incident.getReportedBy().getFullName()));
        labels.add(summaryLabel);

        JPanel panel = createSection(incident.getId() + ": " + incident.getTitle(), labels);
        panel.add(new JScrollPane(description), BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createAnalystSection() {
        JButton assignButton = createButton("Assign", this::assignAnalyst);
        inputs.add(analystBox);
        inputs.add(assignButton);

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        bar.add(analystLabel);
        bar.add(analystBox);
        bar.add(assignButton);
        return createSection("Analyst", bar);
    }

    private JPanel createAssetSection() {
        assetTable.setPreferredScrollableViewportSize(TABLE_SIZE);
        assetTable.getColumnModel().getColumn(0).setPreferredWidth(50);
        assetTable.getColumnModel().getColumn(3).setPreferredWidth(200);
        assetTable.getColumnModel().getColumn(4).setPreferredWidth(55);
        JButton removeAssetButton = new JButton("Remove selected");
        assetTable.enableWithSelection(removeAssetButton);
        removeAssetButton.addActionListener(event -> removeSelectedAsset());

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        bar.add(assetBox);
        bar.add(createButton("Add asset", () -> incident.addAffectedAsset(assetBox.getChoice())));
        bar.add(removeAssetButton);
        inputs.add(bar);

        JPanel section = createSection("Affected assets", new JScrollPane(assetTable));
        section.add(bar, BorderLayout.SOUTH);
        return section;
    }

    private JPanel createNoteSection() {
        noteField.addActionListener(event -> perform(this::addNote));

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        bar.add(authorBox);
        bar.add(noteField);
        bar.add(createButton("Add note", this::addNote));
        inputs.add(bar);

        JPanel section = createSection("Investigation notes", new JScrollPane(noteArea));
        section.add(bar, BorderLayout.SOUTH);
        return section;
    }

    private void assignAnalyst() {
        incident.assignTo(analystBox.getChoice());
        authorBox.setChoice(incident.getAssignedAnalyst());
    }

    private void removeSelectedAsset() {
        Asset asset = incident.getAffectedAssets().get(assetTable.getSelectedRow());
        perform(() -> incident.removeAffectedAsset(asset));
    }

    private void addNote() {
        Analyst author = authorBox.getChoice();
        incident.addLog(author == null ? "" : author.getFullName(), noteField.getText());
        noteField.setText("");
    }

    /** Runs a change and shows the result. If the incident rejects the change, its message is shown. */
    private void perform(Runnable change) {
        try {
            change.run();
            refresh();
        } catch (IllegalArgumentException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(),
                    "Please check your input", JOptionPane.WARNING_MESSAGE);
        }
    }

    private JButton createButton(String text, Runnable change) {
        JButton button = new JButton(text);
        button.addActionListener(event -> perform(change));
        return button;
    }

    /** Creates a text area that wraps long lines and cannot be edited. */
    private static JTextArea createTextArea(int rows) {
        JTextArea area = new JTextArea(rows, 40);
        area.setFont(new JLabel().getFont());
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setEditable(false);
        return area;
    }

    private static JPanel createSection(String title, JComponent content) {
        JPanel panel = new JPanel(new BorderLayout(0, 4));
        panel.setBorder(BorderFactory.createTitledBorder(title));
        panel.add(content, BorderLayout.CENTER);
        return panel;
    }
}
