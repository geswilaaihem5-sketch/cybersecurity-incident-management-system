package cims.ui;

import javax.swing.JComboBox;
import java.awt.Dimension;
import java.util.List;
import java.util.function.Function;

/** A drop-down list whose first entry means "nothing chosen". Every value needs a different text. */
public class ChoiceBox<T> extends JComboBox<String> {
    private static final int EXTRA_WIDTH = 24;

    private final List<T> values;

    public ChoiceBox(String emptyText, List<T> values, Function<T, String> toText) {
        this.values = values;
        addItem(emptyText);
        for (T value : values) {
            addItem(toText.apply(value));
        }
    }

    /** Returns the chosen value, or null if the first entry is selected. */
    public T getChoice() {
        int index = getSelectedIndex();
        return index == 0 ? null : values.get(index - 1);
    }

    /** Selects this value. null selects the first entry. */
    public void setChoice(T value) {
        setSelectedIndex(value == null ? 0 : values.indexOf(value) + 1);
    }

    /** Makes the box a little wider, because Windows would otherwise cut off the longest text. */
    @Override
    public Dimension getPreferredSize() {
        Dimension size = super.getPreferredSize();
        return new Dimension(size.width + EXTRA_WIDTH, size.height);
    }
}
