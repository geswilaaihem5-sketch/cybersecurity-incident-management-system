package cims.ui;

import static cims.Checks.check;

import cims.Checks;
import cims.enums.IncidentStatus;
import cims.repository.InMemoryRepository;
import cims.service.AssetService;
import cims.service.DataSeeder;
import cims.service.IncidentService;
import cims.service.PersonService;

import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.util.List;

/** Checks the screens for assets and people without opening a window. Run main() to execute every check. */
public class AssetAndPeoplePanelTest {
    private static IncidentService incidents;
    private static AssetService assets;
    private static PersonService people;

    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            testTextForm();
            testAssetPanel();
            testPeoplePanel();
        });
        Checks.finish();
    }

    private static void prepare() {
        incidents = new IncidentService(new InMemoryRepository<>());
        assets = new AssetService(new InMemoryRepository<>(), incidents);
        people = new PersonService(new InMemoryRepository<>(), new InMemoryRepository<>(), incidents);
        DataSeeder.load(incidents, assets, people);
    }

    private static void testTextForm() {
        TextForm form = new TextForm("Name", "IP address");
        check("fields start empty", "", form.getText(0));
        form.setTexts("Mail server", "10.0.0.5");
        check("first field", "Mail server", form.getText(0));
        check("second field", "10.0.0.5", form.getText(1));
    }

    private static void testAssetPanel() {
        prepare();
        AssetPanel panel = new AssetPanel(assets, incidents);
        JTable table = ComponentFinder.find(panel, JTable.class).get(0);
        check("all assets", 4, table.getRowCount());
        check("asset row", List.of("AS-001", "Mail server", "10.0.0.5", "Server running Linux", 3, 1),
                ComponentFinder.row(table, 0));
        check("edit needs a selection", false, ComponentFinder.button(panel, "Edit...").isEnabled());
        table.setRowSelectionInterval(0, 0);
        check("edit with a selection", true, ComponentFinder.button(panel, "Edit...").isEnabled());
        check("delete with a selection", true, ComponentFinder.button(panel, "Delete...").isEnabled());

        assets.registerServer("Web server", "10.0.0.9", "Linux");
        panel.refresh();
        check("new asset after refresh", "Web server", table.getValueAt(4, 1));
        check("edit is off after refresh", false, ComponentFinder.button(panel, "Edit...").isEnabled());
    }

    private static void testPeoplePanel() {
        prepare();
        PeoplePanel panel = new PeoplePanel(people, incidents);
        JTable analysts = ComponentFinder.find(panel, JTable.class).get(0);
        JTable reporters = ComponentFinder.find(panel, JTable.class).get(1);
        check("analyst row", List.of("AN-002", "Robin Maier", "robin.maier@example.com", "Network security", 2),
                ComponentFinder.row(analysts, 1));
        check("reporter row", List.of("RE-001", "Sam Klein", "sam.klein@example.com", "Finance"),
                ComponentFinder.row(reporters, 0));

        analysts.setRowSelectionInterval(0, 0);
        check("analyst selected", true, ComponentFinder.button(panel, "Edit analyst...").isEnabled());
        check("no reporter selected", false, ComponentFinder.button(panel, "Edit reporter...").isEnabled());

        incidents.getIncident("INC-004").changeStatus(IncidentStatus.RESOLVED);
        panel.refresh();
        check("unresolved incidents are counted again", 1, analysts.getValueAt(1, 4));
    }
}
