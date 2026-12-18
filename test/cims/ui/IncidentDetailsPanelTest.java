package cims.ui;

import static cims.Checks.check;

import cims.Checks;
import cims.enums.IncidentStatus;
import cims.model.Analyst;
import cims.model.Incident;
import cims.repository.InMemoryRepository;
import cims.service.AssetService;
import cims.service.DataSeeder;
import cims.service.IncidentService;
import cims.service.PersonService;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.util.List;

/** Checks the details of an incident without opening a window. Run main() to execute every check. */
public class IncidentDetailsPanelTest {
    private static Incident incident;
    private static IncidentDetailsPanel panel;

    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            testStatusButtons();
            testAssignAnalyst();
            testAssets();
            testNotes();
            testDeletedAnalyst();
            testClosedIncident();
        });
        Checks.finish();
    }

    /** Opens INC-002: critical, open, unassigned, one server (AS-002), no notes. */
    private static PersonService prepare() {
        IncidentService incidents = new IncidentService(new InMemoryRepository<>());
        AssetService assets = new AssetService(new InMemoryRepository<>(), incidents);
        PersonService people = new PersonService(new InMemoryRepository<>(), new InMemoryRepository<>(), incidents);
        DataSeeder.load(incidents, assets, people);
        incident = incidents.getIncident("INC-002");
        panel = new IncidentDetailsPanel(incident, people.getAllAnalysts(), assets.getAllAssets());
        return people;
    }

    private static void testStatusButtons() {
        prepare();
        check("open: status text", true, labels().contains("Current status: Open"));
        check("open: possible changes", List.of("Change to In progress"), statusButtons());
        press("Change to In progress");
        check("status is changed", IncidentStatus.IN_PROGRESS, incident.getStatus());
        check("in progress: status text", true, labels().contains("Current status: In progress"));
        check("in progress: possible changes", List.of("Change to Resolved"), statusButtons());
        press("Change to Resolved");
        check("resolved: possible changes", List.of("Change to In progress", "Change to Closed"), statusButtons());
        press("Change to Closed");
        check("closed: no more changes", List.of(), statusButtons());
    }

    private static void testAssignAnalyst() {
        prepare();
        check("unassigned", true, labels().contains("Assigned to: Unassigned"));
        box(0).setSelectedItem("AN-002: Robin Maier");
        press("Assign");
        check("analyst is assigned", "Robin Maier", incident.getAssignedAnalyst().getFullName());
        check("analyst is shown", true, labels().contains("Assigned to: Robin Maier"));
        check("analyst becomes the author", "AN-002: Robin Maier", box(2).getSelectedItem());
    }

    private static void testAssets() {
        prepare();
        JTable table = ComponentFinder.find(panel, JTable.class).get(0);
        JButton remove = ComponentFinder.button(panel, "Remove selected");
        check("linked asset is listed", "AS-002", table.getValueAt(0, 0));
        check("remove needs a selection", false, remove.isEnabled());

        box(1).setSelectedItem("AS-004: Finance laptop");
        press("Add asset");
        check("asset is added", 2, incident.getAffectedAssets().size());
        check("added asset is listed", "AS-004", table.getValueAt(1, 0));

        table.setRowSelectionInterval(0, 0);
        check("remove with a selection", true, remove.isEnabled());
        press("Remove selected");
        check("selected asset is removed", "AS-004", incident.getAffectedAssets().get(0).getId());
        check("risk score is updated", true, labels().stream().anyMatch(text -> text.endsWith("Risk score: 4")));
        check("remove is switched off again", false, remove.isEnabled());
    }

    private static void testNotes() {
        prepare();
        JTextArea notes = ComponentFinder.find(panel, JTextArea.class).get(1);
        JTextField note = ComponentFinder.find(panel, JTextField.class).get(0);
        box(2).setSelectedItem("AN-001: Alex Weber");
        note.setText("Port closed in the firewall");
        press("Add note");
        check("note is stored", "Port closed in the firewall", incident.getLogs().get(0).getNote());
        check("author is stored", "Alex Weber", incident.getLogs().get(0).getAuthorName());
        check("note is listed", incident.getLogs().get(0) + "\n", notes.getText());
        check("input field is empty again", "", note.getText());

        note.setText("Scan repeated");
        note.postActionEvent();
        check("Enter adds a note too", true, notes.getText().endsWith("Alex Weber: Scan repeated\n"));
    }

    private static void testDeletedAnalyst() {
        PersonService people = prepare();
        Analyst deleted = people.registerAnalyst("Kim Lang", "kim.lang@example.com", "Cloud");
        incident.assignTo(deleted);
        panel = new IncidentDetailsPanel(incident, List.of(), List.of());
        check("a deleted analyst is still shown", true, labels().contains("Assigned to: Kim Lang"));
        check("but cannot be chosen as author", "Choose author", box(2).getSelectedItem());
    }

    private static void testClosedIncident() {
        prepare();
        incident.addLog("Alex Weber", "Port closed");
        check("open: inputs are visible", List.of("Assign", "Remove selected", "Add asset", "Add note"),
                visibleInputButtons());
        press("Change to In progress");
        press("Change to Resolved");
        check("resolved: inputs are visible", 4, visibleInputButtons().size());
        press("Change to Closed");
        check("closed: no input buttons", List.of(), visibleInputButtons());
        check("closed: no choice boxes", true,
                ComponentFinder.find(panel, JComboBox.class).stream().noneMatch(IncidentDetailsPanelTest::isShown));
        check("closed: no note field", false, isShown(ComponentFinder.find(panel, JTextField.class).get(0)));
        check("closed: the reason is shown", true,
                labels().contains("This incident is closed and cannot be changed."));
        check("closed: notes are still listed", true,
                ComponentFinder.find(panel, JTextArea.class).get(1).getText().endsWith("Port closed\n"));
        check("closed: assets are still listed", 1, ComponentFinder.find(panel, JTable.class).get(0).getRowCount());

        panel = new IncidentDetailsPanel(incident, List.of(), List.of());
        check("a closed incident opens without inputs", List.of(), visibleInputButtons());
    }

    /** Returns the texts of the buttons that change the analyst, the assets or the notes, if they are visible. */
    private static List<String> visibleInputButtons() {
        List<String> inputs = List.of("Assign", "Remove selected", "Add asset", "Add note");
        return inputs.stream().filter(text -> isShown(ComponentFinder.button(panel, text))).toList();
    }

    /** A part is shown if neither itself nor a panel around it is hidden. */
    private static boolean isShown(Component component) {
        for (Component part = component; part != panel; part = part.getParent()) {
            if (!part.isVisible()) {
                return false;
            }
        }
        return true;
    }

    private static void press(String button) {
        ComponentFinder.button(panel, button).doClick();
    }

    private static List<String> labels() {
        return ComponentFinder.find(panel, JLabel.class).stream().map(JLabel::getText).toList();
    }

    private static List<String> statusButtons() {
        return ComponentFinder.find(panel, JButton.class).stream().map(JButton::getText)
                .filter(text -> text != null && text.startsWith("Change to")).toList();
    }

    /** 0 = analyst, 1 = asset, 2 = author. */
    private static JComboBox<?> box(int index) {
        return ComponentFinder.find(panel, JComboBox.class).get(index);
    }
}
