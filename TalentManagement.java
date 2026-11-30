package reeltunes;

import com.reeltunes.db.DBConnection;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

// Displays talent records with availability and talent-agency filtering.
public class TalentManagement extends JPanel 
{
    private final JComboBox<String> availabilityBox = new JComboBox<>(new String[]
    {
        "All", "Available", "Unavailable"
    });
    private final JTextField agencyField = new JTextField(16);

    private final DefaultTableModel tableModel = new DefaultTableModel(new Object[]
    {
        "Talent ID", "Last Name", "First Name", "Gender",
        "Birth Date", "Contact Number", "Talent Agency", "Available"
    }, 0) 
    {
        @Override
        public boolean isCellEditable(int row, int column) 
        {
            return false;
        }
    };
    private final JTable talentTable = new JTable(tableModel);

    public TalentManagement() 
    {
        setLayout(new BorderLayout(8, 8));
        add(buildFilterPanel(), BorderLayout.NORTH);
        add(new JScrollPane(talentTable), BorderLayout.CENTER);
        talentTable.setAutoCreateRowSorter(true);
        loadTalentRecords();
    }

    private JPanel buildFilterPanel() 
    {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panel.setBorder(BorderFactory.createTitledBorder("Talent Filters"));
        JButton applyButton = new JButton("Apply Filter");
        JButton showAllButton = new JButton("Show All");
        JButton refreshButton = new JButton("Refresh");

        panel.add(new JLabel("Availability:"));
        panel.add(availabilityBox);
        panel.add(new JLabel("Talent Agency:"));
        panel.add(agencyField);
        panel.add(applyButton);
        panel.add(showAllButton);
        panel.add(refreshButton);

        applyButton.addActionListener(e -> applyFilter());
        showAllButton.addActionListener(e -> {
            availabilityBox.setSelectedItem("All");
            agencyField.setText("");
            loadTalentRecords();
        });
        refreshButton.addActionListener(e -> loadTalentRecords());
        return panel;
    }

    private void applyFilter() 
    {
        String availability = (String) availabilityBox.getSelectedItem();
        String agency = agencyField.getText().trim();
        StringBuilder sql = new StringBuilder(
                "SELECT talent_id, last_name, first_name, gender, birth_date, " +
                "contact_number, talent_agency, available FROM talent WHERE 1=1");

        if ("Available".equals(availability)) 
        {
            sql.append(" AND available=TRUE");
        } else if ("Unavailable".equals(availability)) 
        {
            sql.append(" AND available=FALSE");
        }
        if (!agency.isEmpty()) 
        {
            sql.append(" AND talent_agency LIKE ?");
        }
        sql.append(" ORDER BY last_name, first_name");
        loadTalentRecords(sql.toString(), agency.isEmpty() ? null : "%" + agency + "%");
    }

    private void loadTalentRecords() 
    {
        loadTalentRecords(
                "SELECT talent_id, last_name, first_name, gender, birth_date, " +
                "contact_number, talent_agency, available FROM talent " +
                "ORDER BY last_name, first_name", null);
    }

    private void loadTalentRecords(String sql, String agencyFilter) 
    {
        tableModel.setRowCount(0);
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) 
        {
            if (agencyFilter != null) 
            {
                statement.setString(1, agencyFilter);
            }
            try (ResultSet result = statement.executeQuery()) 
            {
                while (result.next()) 
                {
                    tableModel.addRow(new Object[]
                    {
                            result.getInt("talent_id"),
                            result.getString("last_name"),
                            result.getString("first_name"),
                            result.getString("gender"),
                            result.getDate("birth_date"),
                            result.getString("contact_number"),
                            result.getString("talent_agency"),
                            result.getBoolean("available") ? "Available" : "Unavailable"
                    });
                }
            }
        } catch (SQLException exception) 
        {
            showDatabaseError("Unable to load talent records.", exception);
        }
    }

    private void showDatabaseError(String message, SQLException exception) 
    {
        JOptionPane.showMessageDialog(this, message + "\n" + exception.getMessage(),
                "Database Error", JOptionPane.ERROR_MESSAGE);
    }
}
