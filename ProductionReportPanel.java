package reeltunes;

import java.awt.BorderLayout;
import java.sql.SQLException;
import java.time.LocalDate;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

// The user picks the Year and Month from drop-downs before generating.

public class ProductionReportPanel extends JPanel {

    private static final String[] MONTHS = {
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    };

    private final ProductionDAO dao = new ProductionDAO();
    private final JComboBox<Integer> yearBox = new JComboBox<>();
    private final JComboBox<String> monthBox = new JComboBox<>(MONTHS);
    private final DefaultTableModel model = new DefaultTableModel(new String[] {
        "Code", "Movie Title", "Shooting Days", "Scenes Scheduled", "Scenes Completed"}, 0) {
        @Override
        public boolean isCellEditable(int row, int col) {
            return false;
        }
    };

    public ProductionReportPanel() {
        setLayout(new BorderLayout());

        int thisYear = LocalDate.now().getYear();
        for (int y = thisYear - 3; y <= thisYear + 2; y++) {
            yearBox.addItem(y);
        }
        yearBox.setSelectedItem(thisYear);

        JButton generate = new JButton("Generate Report");
        generate.addActionListener(e -> generate());

        JPanel top = new JPanel();
        top.add(new JLabel("Year:"));
        top.add(yearBox);
        top.add(new JLabel("Month:"));
        top.add(monthBox);
        top.add(generate);

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(new JTable(model)), BorderLayout.CENTER);
    }

    private void generate() {
        int year = (Integer) yearBox.getSelectedItem();
        int month = monthBox.getSelectedIndex() + 1;   // January is index 0
        try {
            model.setRowCount(0);
            for (Object[] row : dao.scheduleReport(year, month)) {
                model.addRow(row);
            }
            if (model.getRowCount() == 0) {
                JOptionPane.showMessageDialog(this, "No shoots scheduled for "
                    + monthBox.getSelectedItem() + " " + year + ".");
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Database error: " + e.getMessage(),
                                          "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
