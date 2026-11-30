package reeltunes;

import javax.swing.JFrame;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;

// Starts the ReelTunes DB App
public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("ReelTunes");
            JTabbedPane tabs = new JTabbedPane();
            tabs.addTab("Production Records", new ProductionPanel());
            tabs.addTab("Production Schedule Report", new ProductionReportPanel());
            
            // Groupmates: add your tabs here, e.g. tabs.addTab("Talent Records", new TalentPanel());

            frame.add(tabs);
            frame.setSize(1000, 550);
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
