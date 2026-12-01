package reeltunes;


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

// Generates the yearly prop quantity-used and rental-cost report by category.
public class PropReport extends JPanel 
{
    private final JComboBox<Integer> yearBox = new JComboBox<>();
    private final JComboBox<String> monthBox = new JComboBox<>(new String[]
    {
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    });

    private final DefaultTableModel reportModel = new DefaultTableModel(new Object[]
    {
        "Prop Category", "Total Quantity Used", "Total Prop Rental Cost"
    }, 0) 
    {
        @Override
        public boolean isCellEditable(int row, int column) 
        {
            return false;
        }
    };

    private final JLabel totalQuantityLabel = new JLabel("Total Quantity Used: 0");
    private final JLabel totalCostLabel = new JLabel("Total Prop Rental Cost: 0.00");

    public PropReport() 
    {
        setLayout(new BorderLayout(8, 8));
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        controls.setBorder(BorderFactory.createTitledBorder("Report Period"));

        int currentYear = LocalDate.now().getYear();
        for (int year = currentYear - 3; year <= currentYear + 1; year++) 
        {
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

        JPanel totalsPanel = new JPanel(new GridLayout(2, 1));
        totalsPanel.add(totalQuantityLabel);
        totalsPanel.add(totalCostLabel);
        add(totalsPanel, BorderLayout.SOUTH);

        generateButton.addActionListener(e -> generateReport());
    }

    private void generateReport() 
    {
        Integer selectedYear = (Integer) yearBox.getSelectedItem();
        int selectedMonth = monthBox.getSelectedIndex() + 1;
        if (selectedYear == null || selectedMonth < 1 || selectedMonth > 12) return;

        LocalDate monthStart = LocalDate.of(selectedYear, selectedMonth, 1);
        LocalDate nextMonthStart = monthStart.plusMonths(1);

        String sql = "SELECT pr.category, " +
                "COALESCE(SUM(pu.quantity_used), 0) AS total_quantity, " +
                "COALESCE(SUM(pu.quantity_used * pr.rental_cost_per_day), 0) AS total_rental_cost " +
                "FROM prop_usage pu " +
                "JOIN prop pr ON pu.prop_code = pr.prop_code " +
                "JOIN shooting_schedule ss ON pu.schedule_id = ss.schedule_id " +
                "WHERE ss.shoot_date >= ? AND ss.shoot_date < ? " +
                "GROUP BY pr.category ORDER BY pr.category";

        reportModel.setRowCount(0);
        int grandTotalQuantity = 0;
        BigDecimal grandTotalCost = BigDecimal.ZERO;

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) 
        {
            statement.setDate(1, Date.valueOf(monthStart));
            statement.setDate(2, Date.valueOf(nextMonthStart));

            try (ResultSet result = statement.executeQuery()) 
            {
                while (result.next()) 
                {
                    int categoryQuantity = result.getInt("total_quantity");
                    BigDecimal categoryCost = result.getBigDecimal("total_rental_cost");
                    reportModel.addRow(new Object[]
                    {
                            result.getString("category"), categoryQuantity, categoryCost
                    });
                    grandTotalQuantity += categoryQuantity;
                    grandTotalCost = grandTotalCost.add(categoryCost);
                }
            }

            totalQuantityLabel.setText("Total Quantity Used: " + grandTotalQuantity);
            totalCostLabel.setText("Total Prop Rental Cost: " + grandTotalCost.toPlainString());

            if (reportModel.getRowCount() == 0) 
            {
                JOptionPane.showMessageDialog(this, "No prop usage found for the selected time period.",
                        "Prop Usage Report", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (SQLException exception) 
        {
            JOptionPane.showMessageDialog(this, "Could not generate prop usage report.\n" +
                    exception.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
