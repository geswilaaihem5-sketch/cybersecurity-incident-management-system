package cims.ui;

import cims.service.ReportService;

import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import java.io.File;
import java.io.IOException;
import java.nio.file.InvalidPathException;

/** Lets the user choose a file and saves the report there. */
public final class ReportDialog {

    private ReportDialog() {
        // Only static methods, so no object is ever needed.
    }

    public static void show(JComponent parent, ReportService reportService) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Save report");
        chooser.setSelectedFile(new File("incident-report.txt"));
        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File file = withTxtEnding(chooser.getSelectedFile());
        if (file.exists() && !confirmReplacing(parent, file)) {
            return;
        }
        try {
            reportService.exportReport(file.toPath());
            JOptionPane.showMessageDialog(parent, "The report was saved as " + file.getAbsolutePath(),
                    "Report saved", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException | InvalidPathException e) {
            JOptionPane.showMessageDialog(parent, "The report could not be saved as " + file.getAbsolutePath()
                            + ".\nPlease check the file name, that the folder exists and that you may write to it.",
                    "Report not saved", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Adds .txt to the file name if it is missing. */
    static File withTxtEnding(File file) {
        if (file.getName().toLowerCase().endsWith(".txt")) {
            return file;
        }
        return new File(file.getPath() + ".txt");
    }

    private static boolean confirmReplacing(JComponent parent, File file) {
        int answer = JOptionPane.showConfirmDialog(parent,
                "The file " + file.getName() + " already exists. Replace it?",
                "Replace file", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        return answer == JOptionPane.YES_OPTION;
    }
}
