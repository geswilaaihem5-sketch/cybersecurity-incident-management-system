package cims.ui;

import cims.service.AssetService;
import cims.service.IncidentService;
import cims.service.PersonService;
import cims.service.ReportService;

import javax.swing.JFrame;
import javax.swing.JTabbedPane;
import java.awt.Dimension;

/** The main window. Every area of the application gets its own tab. */
public class MainFrame extends JFrame {

    public MainFrame(IncidentService incidentService, AssetService assetService,
                     PersonService personService, ReportService reportService) {
        super("Cybersecurity Incident Management System");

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

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(700, 500));
        setSize(950, 650);
        setLocationRelativeTo(null);
    }
}
