package cims.ui;

import cims.exceptions.EntityInUseException;

import javax.swing.JComponent;
import javax.swing.JOptionPane;

/** Asks before something is deleted and explains it if the deletion is refused. */
public final class DeleteDialog {

    private DeleteDialog() {
        // Only static methods, so no object is ever needed.
    }

    /** Returns true if the item was deleted. */
    public static boolean show(JComponent parent, String itemName, Runnable delete) {
        int answer = JOptionPane.showConfirmDialog(parent,
                "Delete " + itemName + "? This cannot be undone.",
                "Confirm deletion", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) {
            return false;
        }
        try {
            delete.run();
            return true;
        } catch (EntityInUseException e) {
            JOptionPane.showMessageDialog(parent, "Not deleted: " + e.getMessage(),
                    "Deletion refused", JOptionPane.WARNING_MESSAGE);
            return false;
        }
    }
}
