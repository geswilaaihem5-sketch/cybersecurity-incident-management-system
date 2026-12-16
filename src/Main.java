import cims.repository.InMemoryRepository;
import cims.service.AssetService;
import cims.service.DataSeeder;
import cims.service.IncidentService;
import cims.service.PersonService;
import cims.service.ReportService;
import cims.ui.MainFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;

/** Starts the application: creates the services, loads the sample data and opens the window. */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(Main::openWindow);
    }

    private static void openWindow() {
        useSystemLook();

        IncidentService incidentService = new IncidentService(new InMemoryRepository<>());
        AssetService assetService = new AssetService(new InMemoryRepository<>(), incidentService);
        PersonService personService = new PersonService(
                new InMemoryRepository<>(), new InMemoryRepository<>(), incidentService);
        ReportService reportService = new ReportService(incidentService);
        DataSeeder.load(incidentService, assetService, personService);

        new MainFrame(incidentService, assetService, personService, reportService).setVisible(true);
    }

    /** Makes the window look like other programs on this computer. */
    private static void useSystemLook() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (ReflectiveOperationException | UnsupportedLookAndFeelException e) {
            System.err.println("The standard Java look is used: " + e.getMessage());
        }
    }
}
