package cims.ui;

import javax.swing.JButton;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;

/** Small helper for the tests of the screens: finds the parts inside a panel. */
public final class ComponentFinder {

    private ComponentFinder() {
    }

    /** Collects all components of one type, including those inside other components. */
    public static <T extends Component> List<T> find(Container container, Class<T> type) {
        List<T> found = new ArrayList<>();
        for (Component component : container.getComponents()) {
            if (type.isInstance(component) && !(component instanceof TableCellRenderer)) {
                found.add(type.cast(component));
            } else if (component instanceof Container inner) {
                found.addAll(find(inner, type));
            }
        }
        return found;
    }

    public static JButton button(Container container, String text) {
        return find(container, JButton.class).stream()
                .filter(button -> text.equals(button.getText()))
                .findFirst().orElseThrow();
    }

    /** Returns all values of one table row. */
    public static List<Object> row(JTable table, int row) {
        List<Object> values = new ArrayList<>();
        for (int column = 0; column < table.getColumnCount(); column++) {
            values.add(table.getValueAt(row, column));
        }
        return values;
    }
}
