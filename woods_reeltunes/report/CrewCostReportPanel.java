package com.reeltunes.report;

import com.reeltunes.db.DBConnection;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

/** Generates the required monthly crew count and labor-cost report by department. */
public class CrewCostReportPanel extends JPanel {
    private final JComboBox<Integer> yearBox = new JComboBox<>();
    private final JComboBox<String> monthBox = new JComboBox<>(new String[]{
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
    });
    private final DefaultTableModel reportModel = new DefaultTableModel(new Object[]{
            "Department", "Crew Members Assigned", "Total Labor Cost"
    }, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JLabel totalLabel = new JLabel("Total Labor Cost: 0.00");

    public CrewCostReportPanel() {
        setLayout(new BorderLayout(8, 8));
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        controls.setBorder(BorderFactory.createTitledBorder("Report Period"));

        int currentYear = LocalDate.now().getYear();
        for (int year = currentYear - 3; year <= currentYear + 1; year++) {
            yearBox.addItem(year);
        }
        JButton generateButton = new JButton("Generate Report");
        controls.add(new JLabel("Year:"));
        controls.add(yearBox);
        controls.add(new JLabel("Month:"));
        controls.add(monthBox);
        controls.add(generateButton);

        add(controls, BorderLayout.NORTH);
        add(new JScrollPane(new JTable(reportModel)), BorderLayout.CENTER);
        add(totalLabel, BorderLayout.SOUTH);
        generateButton.addActionListener(e -> generateReport());
    }

    private void generateReport() {
        Integer selectedYear = (Integer) yearBox.getSelectedItem();
        int selectedMonth = monthBox.getSelectedIndex() + 1;
        if (selectedYear == null || selectedMonth < 1 || selectedMonth > 12) return;

        LocalDate monthStart = LocalDate.of(selectedYear, selectedMonth, 1);
        LocalDate nextMonthStart = monthStart.plusMonths(1);

        // Matches the group's schema: crew_assignment -> shooting_schedule -> crew_member.
        // A crew member is counted once per department for the selected month;
        // labor cost includes every qualifying assignment's days_worked * daily_rate.
        String sql = "SELECT cm.department, " +
                "COUNT(DISTINCT cm.crew_id) AS crew_count, " +
                "COALESCE(SUM(ca.days_worked * cm.daily_rate), 0) AS labor_cost " +
                "FROM crew_assignment ca " +
                "JOIN crew_member cm ON ca.crew_id = cm.crew_id " +
                "JOIN shooting_schedule ss ON ca.schedule_id = ss.schedule_id " +
                "WHERE ss.shoot_date >= ? AND ss.shoot_date < ? " +
                "GROUP BY cm.department ORDER BY cm.department";

        reportModel.setRowCount(0);
        BigDecimal grandTotal = BigDecimal.ZERO;
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setDate(1, Date.valueOf(monthStart));
            statement.setDate(2, Date.valueOf(nextMonthStart));
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    BigDecimal departmentCost = result.getBigDecimal("labor_cost");
                    reportModel.addRow(new Object[]{
                            result.getString("department"),
                            result.getInt("crew_count"),
                            departmentCost
                    });
                    grandTotal = grandTotal.add(departmentCost);
                }
            }
            totalLabel.setText("Total Labor Cost: " + grandTotal.toPlainString());
            if (reportModel.getRowCount() == 0) {
                JOptionPane.showMessageDialog(this, "No crew assignments found for the selected month.",
                        "Crew Cost Report", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (SQLException exception) {
            JOptionPane.showMessageDialog(this, "Could not generate crew cost report.\n" + exception.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
