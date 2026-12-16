package cims.ui;

import static cims.Checks.check;

import cims.Checks;
import cims.enums.IncidentCategory;
import cims.enums.IncidentStatus;
import cims.enums.Severity;
import cims.model.Analyst;
import cims.model.Incident;
import cims.model.Reporter;
import cims.repository.InMemoryRepository;
import cims.service.IncidentService;
import cims.service.ReportService;

import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.awt.Container;
import java.io.File;
import java.util.List;
import java.util.Locale;

/** Checks what the dashboard shows, without opening a window. Run main() to execute every check. */
public class DashboardPanelTest {

    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            testTexts();
            testDashboard();
            testTextOnTurkishComputer();
        });
        Checks.finish();
    }

    private static void testTexts() {
        check("one word", "Critical", DisplayText.of(Severity.CRITICAL));
        check("two words", "In progress", DisplayText.of(IncidentStatus.IN_PROGRESS));
        check("file name without ending", "report.txt", ReportDialog.withTxtEnding(new File("report")).getName());
        check("file name with ending", "Report.TXT", ReportDialog.withTxtEnding(new File("Report.TXT")).getName());
        check("three words", "Denial of service", DisplayText.of(IncidentCategory.DENIAL_OF_SERVICE));
    }

    private static void testTextOnTurkishComputer() {
        Locale.setDefault(Locale.forLanguageTag("tr-TR"));
        check("text on a Turkish computer", "Critical", DisplayText.of(Severity.CRITICAL));
    }

    private static void testDashboard() {
        IncidentService incidents = new IncidentService(new InMemoryRepository<>());
        DashboardPanel dashboard = new DashboardPanel(incidents, new ReportService(incidents));
        check("empty: numbers", List.of("0", "0", "0"), labels(dashboard).subList(0, 3));
        check("empty: no table rows", 0, table(dashboard).getRowCount());

        Reporter reporter = new Reporter("RE-001", "Sam Klein", "sam.klein@example.com", "Finance");
        incidents.reportIncident("Virus found", "D", Severity.LOW, IncidentCategory.MALWARE, reporter);
        Incident port = incidents.reportIncident("Open port", "D", Severity.CRITICAL,
                IncidentCategory.MISCONFIGURATION, reporter);
        dashboard.refresh();
        check("all labels after refresh", List.of("2", "2", "4",
                "Low", "1", "Medium", "0", "High", "0", "Critical", "1",
                "Open", "2", "In progress", "0", "Resolved", "0", "Closed", "0"), labels(dashboard));
        check("highest risk in first row", List.of(4, "INC-002", "Open port", "Critical", "Open", "Unassigned"),
                ComponentFinder.row(table(dashboard), 0));
        check("table cannot be edited", false, table(dashboard).isCellEditable(0, 2));

        port.assignTo(new Analyst("AN-001", "Alex Weber", "alex.weber@example.com", "Networks"));
        dashboard.refresh();
        check("analyst is shown", "Alex Weber", table(dashboard).getValueAt(0, 5));

        port.changeStatus(IncidentStatus.IN_PROGRESS);
        port.changeStatus(IncidentStatus.RESOLVED);
        dashboard.refresh();
        check("numbers after resolving", List.of("2", "1", "1"), labels(dashboard).subList(0, 3));
        check("resolved incident left the table", 1, table(dashboard).getRowCount());
    }

    private static List<String> labels(Container container) {
        return ComponentFinder.find(container, JLabel.class).stream().map(JLabel::getText).toList();
    }

    private static JTable table(Container container) {
        return ComponentFinder.find(container, JTable.class).get(0);
    }
}
