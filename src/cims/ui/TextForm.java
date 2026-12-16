package cims.ui;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.GridLayout;

/** A simple form with one text field per label. */
public class TextForm extends JPanel {
    private final JTextField[] fields;

    public TextForm(String... labels) {
        super(new GridLayout(0, 2, 8, 8));
        fields = new JTextField[labels.length];
        for (int i = 0; i < labels.length; i++) {
            fields[i] = new JTextField(20);
            add(new JLabel(labels[i]));
            add(fields[i]);
        }
    }

    /** Fills the fields from first to last. */
    public void setTexts(String... texts) {
        for (int i = 0; i < texts.length; i++) {
            fields[i].setText(texts[i]);
        }
    }

    /** Returns the text of a field. The first field has the index 0. */
    public String getText(int index) {
        return fields[index].getText();
    }
}
