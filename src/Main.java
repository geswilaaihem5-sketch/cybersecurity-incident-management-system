import cims.repository.InMemoryRepository;
import cims.service.AssetService;
import cims.service.DataSeeder;
import cims.service.IncidentService;
import cims.service.PersonService;
import cims.service.ReportService;
import cims.service.StorageService;
import cims.ui.MainFrame;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import java.io.IOException;
import java.nio.file.Path;

/** Starts the application: creates the services, loads the data and opens the window. */
public class Main {
    private static final String DATA_FILE_NAME = "cims-data.properties";

    /** The data is kept in the user's home folder, or in the file given as the first argument. */
    public static void main(String[] args) {
        Path dataFile = args.length > 0
                ? Path.of(args[0])
                : Path.of(System.getProperty("user.home"), DATA_FILE_NAME);
        SwingUtilities.invokeLater(() -> openWindow(dataFile));
    }

    private static void openWindow(Path dataFile) {
        useSystemLook();

        IncidentService incidentService = new IncidentService(new InMemoryRepository<>());
        AssetService assetService = new AssetService(new InMemoryRepository<>(), incidentService);
        PersonService personService = new PersonService(
                new InMemoryRepository<>(), new InMemoryRepository<>(), incidentService);
        ReportService reportService = new ReportService(incidentService);
        StorageService storageService = new StorageService(dataFile, incidentService, assetService, personService);
        if (storageService.hasSavedData()) {
            try {
                storageService.load();
            } catch (IOException e) {
                showLoadingError(dataFile, e);
                return;
            }
        } else {
            DataSeeder.load(incidentService, assetService, personService);
        }

        new MainFrame(incidentService, assetService, personService, reportService, storageService).setVisible(true);
    }

    /** The program does not start with other data, because closing it would then replace the user's file. */
    private static void showLoadingError(Path dataFile, IOException error) {
        JOptionPane.showMessageDialog(null, "The saved data could not be loaded from " + dataFile.toAbsolutePath()
                        + ".\n" + error.getMessage()
                        + "\n\nThe file was not changed. Repair it, or move it away to start with the sample data.",
                "Data not loaded", JOptionPane.ERROR_MESSAGE);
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
