package cims.ui;

import cims.service.AssetService;
import cims.service.IncidentService;
import cims.service.PersonService;
import cims.service.ReportService;
import cims.service.StorageService;

import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JTabbedPane;
import javax.swing.KeyStroke;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;

/** The main window. Every area of the application gets its own tab. Closing it saves the data. */
public class MainFrame extends JFrame {
    private final StorageService storageService;

    public MainFrame(IncidentService incidentService, AssetService assetService,
                     PersonService personService, ReportService reportService,
                     StorageService storageService) {
        super("Cybersecurity Incident Management System");
        this.storageService = storageService;

        DashboardPanel dashboard = new DashboardPanel(incidentService, reportService);
        IncidentPanel incidents = new IncidentPanel(incidentService, assetService, personService);
        AssetPanel assets = new AssetPanel(assetService, incidentService);
        PeoplePanel people = new PeoplePanel(personService, incidentService);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Dashboard", dashboard);
        tabs.addTab("Incidents", incidents);
        tabs.addTab("Assets", assets);
        tabs.addTab("People", people);
        tabs.addChangeListener(event -> {
            dashboard.refresh();
            incidents.refresh();
            assets.refresh();
            people.refresh();
        });
        add(tabs);
        setJMenuBar(createMenuBar());

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                saveAndExit();
            }
        });
        setMinimumSize(new Dimension(700, 500));
        setSize(950, 650);
        setLocationRelativeTo(null);
    }

    private JMenuBar createMenuBar() {
        JMenuItem saveItem = new JMenuItem("Save data");
        saveItem.setAccelerator(KeyStroke.getKeyStroke("control S"));
        saveItem.addActionListener(event -> saveData());
        JMenuItem exitItem = new JMenuItem("Save and exit");
        exitItem.addActionListener(event -> saveAndExit());

        JMenu fileMenu = new JMenu("File");
        fileMenu.add(saveItem);
        fileMenu.add(exitItem);
        JMenuBar menuBar = new JMenuBar();
        menuBar.add(fileMenu);
        return menuBar;
    }

    private void saveData() {
        try {
            storageService.save();
            JOptionPane.showMessageDialog(this, "The data was saved in " + storageService.getFile().toAbsolutePath(),
                    "Data saved", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, describeSaveError(), "Data not saved", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Saves the data and ends the program. If saving fails, the user decides whether to close anyway. */
    private void saveAndExit() {
        try {
            storageService.save();
        } catch (IOException e) {
            int answer = JOptionPane.showConfirmDialog(this,
                    describeSaveError() + "\nClose anyway? All changes since the last save will be lost.",
                    "Data not saved", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (answer != JOptionPane.YES_OPTION) {
                return;
            }
        }
        System.exit(0);
    }

    private String describeSaveError() {
        return "The data could not be saved in " + storageService.getFile().toAbsolutePath()
                + ".\nPlease check that the folder exists and that you may write to it.";
    }
}
