package cims.ui;

import javax.swing.JComponent;
import javax.swing.JOptionPane;

/** Shows a form in a dialog and keeps it open until the input is valid or the user cancels. */
public final class FormDialog {

    private FormDialog() {
        // Only static methods, so no object is ever needed.
    }

    /** Returns true if the input was saved, or false if the user cancelled. */
    public static boolean show(JComponent parent, JComponent form, String title, Runnable save) {
        while (JOptionPane.showConfirmDialog(parent, form, title,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                save.run();
                return true;
            } catch (IllegalArgumentException e) {
                JOptionPane.showMessageDialog(parent, e.getMessage(),
                        "Please check your input", JOptionPane.WARNING_MESSAGE);
            }
        }
        return false;
    }
}
