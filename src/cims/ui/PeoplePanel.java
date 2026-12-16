package cims.ui;

import cims.model.Analyst;
import cims.model.Person;
import cims.model.Reporter;
import cims.service.IncidentService;
import cims.service.PersonService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.List;

/** Lists analysts and reporters. Both can be added and edited, but only analysts can be deleted. */
public class PeoplePanel extends JPanel {
    private final PersonService personService;
    private final IncidentService incidentService;
    private final ReadOnlyTable analystTable =
            new ReadOnlyTable("ID", "Full name", "Email", "Specialisation", "Unresolved");
    private final ReadOnlyTable reporterTable =
            new ReadOnlyTable("ID", "Full name", "Email", "Department");

    /** The people in the two tables, in the same order as the rows. */
    private List<Analyst> shownAnalysts = List.of();
    private List<Reporter> shownReporters = List.of();

    public PeoplePanel(PersonService personService, IncidentService incidentService) {
        super(new GridLayout(2, 1, 8, 8));
        this.personService = personService;
        this.incidentService = incidentService;

        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        add(createAnalystSection());
        add(createReporterSection());
        refresh();
    }

    public void refresh() {
        shownAnalysts = personService.getAllAnalysts();
        analystTable.clear();
        for (Analyst analyst : shownAnalysts) {
            analystTable.addRow(analyst.getId(), analyst.getFullName(), analyst.getEmail(),
                    analyst.getSpecialisation(),
                    IncidentService.countUnresolved(incidentService.getIncidentsAssignedTo(analyst)));
        }

        shownReporters = personService.getAllReporters();
        reporterTable.clear();
        for (Reporter reporter : shownReporters) {
            reporterTable.addRow(reporter.getId(), reporter.getFullName(), reporter.getEmail(),
                    reporter.getDepartment());
        }
    }

    private JPanel createAnalystSection() {
        JButton addButton = new JButton("Add analyst...");
        JButton editButton = new JButton("Edit analyst...");
        JButton deleteButton = new JButton("Delete analyst...");
        addButton.addActionListener(event -> addAnalyst());
        editButton.addActionListener(event -> editPerson(shownAnalysts, analystTable));
        deleteButton.addActionListener(event -> deleteAnalyst());
        analystTable.enableWithSelection(editButton, deleteButton);
        return createSection("Analysts", analystTable, addButton, editButton, deleteButton);
    }

    private JPanel createReporterSection() {
        JButton addButton = new JButton("Add reporter...");
        JButton editButton = new JButton("Edit reporter...");
        addButton.addActionListener(event -> addReporter());
        editButton.addActionListener(event -> editPerson(shownReporters, reporterTable));
        reporterTable.enableWithSelection(editButton);
        return createSection("Reporters", reporterTable, addButton, editButton);
    }

    private static JPanel createSection(String title, ReadOnlyTable table, JButton... buttons) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        for (JButton button : buttons) {
            bar.add(button);
        }
        JPanel section = new JPanel(new BorderLayout());
        section.setBorder(BorderFactory.createTitledBorder(title));
        section.add(new JScrollPane(table), BorderLayout.CENTER);
        section.add(bar, BorderLayout.SOUTH);
        return section;
    }

    private void addAnalyst() {
        TextForm form = new TextForm("Full name", "Email", "Specialisation");
        if (FormDialog.show(this, form, "Add analyst", () ->
                personService.registerAnalyst(form.getText(0), form.getText(1), form.getText(2)))) {
            refresh();
            analystTable.selectRow(shownAnalysts.size() - 1);
        }
    }

    private void addReporter() {
        TextForm form = new TextForm("Full name", "Email", "Department");
        if (FormDialog.show(this, form, "Add reporter", () ->
                personService.registerReporter(form.getText(0), form.getText(1), form.getText(2)))) {
            refresh();
            reporterTable.selectRow(shownReporters.size() - 1);
        }
    }

    /** Edits the selected person of a table. Works for analysts and reporters. */
    private void editPerson(List<? extends Person> people, ReadOnlyTable table) {
        int row = table.getSelectedRow();
        Person person = people.get(row);
        TextForm form = new TextForm("Full name", "Email", person.getDetailName());
        form.setTexts(person.getFullName(), person.getEmail(), person.getDetail());
        if (FormDialog.show(this, form, "Edit " + person.getId(), () ->
                person.updateDetails(form.getText(0), form.getText(1), form.getText(2)))) {
            refresh();
            table.selectRow(row);
        }
    }

    private void deleteAnalyst() {
        Analyst analyst = shownAnalysts.get(analystTable.getSelectedRow());
        if (DeleteDialog.show(this, DisplayText.withId(analyst),
                () -> personService.deleteAnalyst(analyst.getId()))) {
            refresh();
        }
    }
}
