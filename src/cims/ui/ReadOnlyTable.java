package cims.ui;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

/** A table for displaying data. The user can select one row, but not type into it. */
public class ReadOnlyTable extends JTable {
    private final DefaultTableModel rows;

    public ReadOnlyTable(String... columns) {
        rows = new DefaultTableModel(columns, 0);
        setModel(rows);
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        // Swing would interpret a text starting with <html>. User input must be shown as plain text.
        ((JComponent) getDefaultRenderer(Object.class)).putClientProperty("html.disable", true);
    }

    @Override
    public boolean isCellEditable(int row, int column) {
        return false;
    }

    public void addRow(Object... values) {
        rows.addRow(values);
    }

    public void clear() {
        rows.setRowCount(0);
    }

    /** Selects a row and scrolls to it. */
    public void selectRow(int row) {
        setRowSelectionInterval(row, row);
        scrollRectToVisible(getCellRect(row, 0, true));
    }

    /** Makes buttons usable only while a row is selected. */
    public void enableWithSelection(JButton... buttons) {
        for (JButton button : buttons) {
            button.setEnabled(false);
            getSelectionModel().addListSelectionListener(event -> button.setEnabled(getSelectedRow() != -1));
        }
    }
}
