package com.reeltunes;

import com.reeltunes.prop.PropManagementPanel;
import com.reeltunes.report.CrewCostReportPanel;

import javax.swing.JFrame;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;

/** Standalone launcher for testing Woods' two modules before group integration. */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("ReelTunes - Woods' Modules");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(1050, 680);
            frame.setLocationRelativeTo(null);

            JTabbedPane tabs = new JTabbedPane();
            tabs.addTab("Prop Record Management", new PropManagementPanel());
            tabs.addTab("Crew Cost Report", new CrewCostReportPanel());
            frame.add(tabs);
            frame.setVisible(true);
        });
    }
}
