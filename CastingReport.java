package reeltunes;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

public class CastingReport extends JPanel {

    private JComboBox<Integer> cmbYear;
    private JComboBox<String> cmbMonth;
    private JTable table;
    private DefaultTableModel model;

    private final String[] months = {
        "January", "February", "March", "April",
        "May", "June", "July", "August",
        "September", "October", "November", "December"
    };

    public CastingReport() {

        setLayout(new BorderLayout(10, 10));

        // ================= FILTER PANEL =================

        JPanel filterPanel = new JPanel(
            new FlowLayout(FlowLayout.LEFT));

        filterPanel.setBorder(
            BorderFactory.createTitledBorder("Report Period"));

        cmbYear = new JComboBox<>();

        for (int year = 2020; year <= 2035; year++) {
            cmbYear.addItem(year);
        }

        cmbYear.setSelectedItem(2026);

        cmbMonth = new JComboBox<>(months);
        cmbMonth.setSelectedIndex(0);

        JButton btnGenerate = new JButton("Generate Report");

        filterPanel.add(new JLabel("Year:"));
        filterPanel.add(cmbYear);

        filterPanel.add(new JLabel("Month:"));
        filterPanel.add(cmbMonth);

        filterPanel.add(btnGenerate);

        // ================= REPORT TABLE =================

        model = new DefaultTableModel(
            new String[]{
                "Production Code",
                "Movie Title",
                "Total Auditions",
                "Total Talents Cast"
            }, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        table = new JTable(model);

        JScrollPane scrollPane = new JScrollPane(table);

        add(filterPanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);

        btnGenerate.addActionListener(e -> generateReport());
    }

    // ================= GENERATE CASTING REPORT =================

    private void generateReport() {

        model.setRowCount(0);

        Integer selectedYear = (Integer) cmbYear.getSelectedItem();
        int month = cmbMonth.getSelectedIndex() + 1;

        if (selectedYear == null || month < 1) {
            JOptionPane.showMessageDialog(this,
                "Please select a valid report period.");
            return;
        }

        int year = selectedYear;

        String sql =
            "SELECT " +
            "p.production_code, " +
            "p.movie_title, " +
            "COUNT(a.audition_id) AS total_auditions, " +
            "COUNT(DISTINCT CASE " +
            "WHEN a.result = 'cast' THEN a.talent_id " +
            "END) AS total_talents_cast " +
            "FROM production p " +
            "LEFT JOIN audition a " +
            "ON p.production_code = a.production_code " +
            "AND YEAR(a.audition_date) = ? " +
            "AND MONTH(a.audition_date) = ? " +
            "GROUP BY p.production_code, p.movie_title " +
            "ORDER BY p.movie_title";

        try (Connection conn = DBConnection.getConnection()) {

            if (conn == null) {
                throw new SQLException("Database connection is unavailable.");
            }

            try (PreparedStatement pst = conn.prepareStatement(sql)) {

                pst.setInt(1, year);
                pst.setInt(2, month);

                try (ResultSet rs = pst.executeQuery()) {

                    while (rs.next()) {

                        model.addRow(new Object[]{
                            rs.getString("production_code"),
                            rs.getString("movie_title"),
                            rs.getInt("total_auditions"),
                            rs.getInt("total_talents_cast")
                        });
                    }
                }
            }

            if (model.getRowCount() == 0) {
                JOptionPane.showMessageDialog(this,
                    "No production records found.");
            }

        } catch (SQLException ex) {

            JOptionPane.showMessageDialog(this,
                "Unable to generate casting report.\n" +
                ex.getMessage(),
                "Database Error",
                JOptionPane.ERROR_MESSAGE);
        }
    }
}
