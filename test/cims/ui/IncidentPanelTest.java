package cims.ui;

import static cims.Checks.check;

import cims.Checks;
import cims.enums.IncidentStatus;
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
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.util.ArrayList;
import java.util.List;

/** Checks the incident list with the sample data, without opening a window. Run main() to execute every check. */
public class IncidentPanelTest {
    private static IncidentService incidents;
    private static IncidentPanel panel;
    private static JTable table;

    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            testListAndFilters();
            testButtonsAndSelection();
            testClosedIncidentCannotBeEdited();
            testHtmlIsShownAsText();
        });
        Checks.finish();
    }

    private static void prepare() {
        incidents = new IncidentService(new InMemoryRepository<>());
        PersonService people = new PersonService(new InMemoryRepository<>(), new InMemoryRepository<>(), incidents);
        AssetService assets = new AssetService(new InMemoryRepository<>(), incidents);
        DataSeeder.load(incidents, assets, people);
        panel = new IncidentPanel(incidents, assets, people);
        table = ComponentFinder.find(panel, JTable.class).get(0);
    }

    private static void testListAndFilters() {
        prepare();
        JTextField search = ComponentFinder.find(panel, JTextField.class).get(0);
        JComboBox<?> severity = ComponentFinder.find(panel, JComboBox.class).get(0);
        JComboBox<?> status = ComponentFinder.find(panel, JComboBox.class).get(1);
        check("all incidents", 6, table.getRowCount());
        check("count text", "6 of 6 incidents shown", countText());
        check("first row", List.of("INC-001", "Suspicious email", "High", "Phishing", "In progress", 3, "Alex Weber"),
                ComponentFinder.row(table, 0).subList(0, 7));

        search.setText("laptop");
        button("Search").doClick();
        check("search button", List.of("INC-003"), ids());
        search.setText("firewall");
        search.postActionEvent();
        check("search with Enter", List.of("INC-005"), ids());

        button("Clear").doClick();
        severity.setSelectedItem("High");
        check("severity filter", List.of("INC-001", "INC-005"), ids());
        status.setSelectedItem("Open");
        check("severity and status filter", List.of("INC-005"), ids());
        check("count text with filter", "1 of 6 incidents shown", countText());
        button("Clear").doClick();
        check("clear shows everything", 6, table.getRowCount());
        check("clear resets the filters", "All severities", severity.getSelectedItem());
    }

    private static void testButtonsAndSelection() {
        prepare();
        check("details need a selection", false, button("Details...").isEnabled());
        check("edit needs a selection", false, button("Edit...").isEnabled());
        check("delete needs a selection", false, button("Delete...").isEnabled());
        table.setRowSelectionInterval(1, 1);
        check("details with a selection", true, button("Details...").isEnabled());
        check("edit with a selection", true, button("Edit...").isEnabled());
        check("delete with a selection", true, button("Delete...").isEnabled());

        incidents.deleteIncident("INC-001");
        panel.refresh();
        check("same incident stays selected", "INC-002", table.getValueAt(table.getSelectedRow(), 0));
        incidents.deleteIncident("INC-002");
        panel.refresh();
        check("no selection after the incident is gone", -1, table.getSelectedRow());
        check("edit is switched off again", false, button("Edit...").isEnabled());
    }

    private static void testClosedIncidentCannotBeEdited() {
        prepare();
        table.setRowSelectionInterval(5, 5);
        check("closed incident is selected", "Closed", table.getValueAt(5, 4));
        check("closed: no editing", false, button("Edit...").isEnabled());
        check("closed: details", true, button("Details...").isEnabled());
        check("closed: delete", true, button("Delete...").isEnabled());
        table.setRowSelectionInterval(2, 2);
        check("resolved: editing", true, button("Edit...").isEnabled());

        incidents.getIncident("INC-003").changeStatus(IncidentStatus.CLOSED);
        panel.refresh();
        check("same incident after closing", "INC-003", table.getValueAt(table.getSelectedRow(), 0));
        check("closed now: no editing", false, button("Edit...").isEnabled());

        table.setRowSelectionInterval(5, 5);
        ComponentFinder.find(panel, JTextField.class).get(0).setText("INC-001");
        button("Search").doClick();
        check("selection is gone after a search", false, button("Edit...").isEnabled());
    }

    private static void testHtmlIsShownAsText() {
        prepare();
        Incident incident = incidents.getIncident("INC-001");
        incident.setTitle("<html><h1>Big</h1>");
        panel.refresh();
        JLabel cell = (JLabel) table.prepareRenderer(table.getCellRenderer(0, 1), 0, 1);
        check("cell holds the typed text", "<html><h1>Big</h1>", cell.getText());
        check("text is not interpreted as HTML", true, cell.getClientProperty("html") == null);
    }

    private static List<Object> ids() {
        List<Object> ids = new ArrayList<>();
        for (int row = 0; row < table.getRowCount(); row++) {
            ids.add(table.getValueAt(row, 0));
        }
        return ids;
    }

    private static String countText() {
        return ComponentFinder.find(panel, JLabel.class).get(0).getText();
    }

    private static JButton button(String text) {
        return ComponentFinder.button(panel, text);
    }
}
