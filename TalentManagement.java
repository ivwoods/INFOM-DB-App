package reeltunes;


import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.Connection;
import java.sql.Date;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

// Manages talent records with CRUD operations and filtering.
public class TalentManagement extends JPanel 
{
    private final JComboBox<String> availabilityBox = new JComboBox<>(new String[]
    {
        "All", "Available", "Unavailable"
    });
    private final JTextField agencyField = new JTextField(16);

    private final JTextField lastNameField = new JTextField(16);
    private final JTextField firstNameField = new JTextField(16);
    private final JTextField genderField = new JTextField(16);
    private final JTextField birthDateField = new JTextField(16);
    private final JTextField contactField = new JTextField(16);
    private final JTextField talentAgencyField = new JTextField(16);
    private final JCheckBox availableCheckBox = new JCheckBox("Available", true);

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
        add(buildFormPanel(), BorderLayout.SOUTH);
        talentTable.setAutoCreateRowSorter(true);
        talentTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        talentTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && talentTable.getSelectedRow() >= 0)
            {
                populateForm();
            }
        });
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
        refreshButton.addActionListener(e -> applyFilter());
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
        clearForm();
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

    private JPanel buildFormPanel()
    {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setBorder(BorderFactory.createTitledBorder("Talent Information"));
        JPanel fields = new JPanel(new GridLayout(0, 4, 5, 5));
        fields.add(new JLabel("Last Name:"));
        fields.add(lastNameField);
        fields.add(new JLabel("First Name:"));
        fields.add(firstNameField);
        fields.add(new JLabel("Gender:"));
        fields.add(genderField);
        fields.add(new JLabel("Birth Date (YYYY-MM-DD):"));
        fields.add(birthDateField);
        fields.add(new JLabel("Contact Number:"));
        fields.add(contactField);
        fields.add(new JLabel("Talent Agency:"));
        fields.add(talentAgencyField);
        fields.add(new JLabel("Availability:"));
        fields.add(availableCheckBox);
        panel.add(fields, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton addButton = new JButton("Add Talent");
        JButton updateButton = new JButton("Update Talent");
        JButton deleteButton = new JButton("Delete Talent");
        JButton clearButton = new JButton("Clear Form");
        buttons.add(addButton);
        buttons.add(updateButton);
        buttons.add(deleteButton);
        buttons.add(clearButton);
        addButton.addActionListener(e -> addTalent());
        updateButton.addActionListener(e -> updateTalent());
        deleteButton.addActionListener(e -> deleteTalent());
        clearButton.addActionListener(e -> clearForm());
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private int getSelectedModelRow()
    {
        int row = talentTable.getSelectedRow();
        return row < 0 ? -1 : talentTable.convertRowIndexToModel(row);
    }

    private void populateForm()
    {
        int row = getSelectedModelRow();
        if (row < 0) return;
        lastNameField.setText(cellText(row, 1));
        firstNameField.setText(cellText(row, 2));
        genderField.setText(cellText(row, 3));
        birthDateField.setText(cellText(row, 4));
        contactField.setText(cellText(row, 5));
        talentAgencyField.setText(cellText(row, 6));
        availableCheckBox.setSelected("Available".equals(cellText(row, 7)));
    }

    private String cellText(int row, int column)
    {
        Object value = tableModel.getValueAt(row, column);
        return value == null ? "" : value.toString();
    }

    private void clearForm()
    {
        talentTable.clearSelection();
        lastNameField.setText("");
        firstNameField.setText("");
        genderField.setText("");
        birthDateField.setText("");
        contactField.setText("");
        talentAgencyField.setText("");
        availableCheckBox.setSelected(true);
    }

    private Date validateForm()
    {
        if (lastNameField.getText().trim().isEmpty() ||
                firstNameField.getText().trim().isEmpty())
        {
            throw new IllegalArgumentException("First and last names are required.");
        }
        validateLength(lastNameField, 60, "Last name");
        validateLength(firstNameField, 60, "First name");
        validateLength(genderField, 20, "Gender");
        validateLength(contactField, 25, "Contact number");
        validateLength(talentAgencyField, 100, "Talent agency");
        String birthDate = birthDateField.getText().trim();
        if (birthDate.isEmpty()) return null;
        try
        {
            if (!birthDate.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}"))
                throw new IllegalArgumentException("Enter a valid birth date (YYYY-MM-DD).");
            LocalDate date = LocalDate.parse(birthDate);
            if (date.getYear() < 1000)
                throw new IllegalArgumentException("Birth date must be in year 1000 or later.");
            if (date.isAfter(LocalDate.now()))
            {
                throw new IllegalArgumentException("Birth date cannot be in the future.");
            }
            return Date.valueOf(date);
        } catch (DateTimeParseException exception)
        {
            throw new IllegalArgumentException("Enter a valid birth date (YYYY-MM-DD).");
        }
    }

    private void validateLength(JTextField field, int max, String label)
    {
        String value = field.getText().trim();
        if (value.codePointCount(0, value.length()) > max)
            throw new IllegalArgumentException(label + " must not exceed " + max + " characters.");
    }

    private String optionalText(JTextField field)
    {
        String value = field.getText().trim();
        return value.isEmpty() ? null : value;
    }

    private void setTalentParameters(PreparedStatement statement, Date birthDate)
            throws SQLException
    {
        statement.setString(1, lastNameField.getText().trim());
        statement.setString(2, firstNameField.getText().trim());
        statement.setString(3, optionalText(genderField));
        statement.setDate(4, birthDate);
        statement.setString(5, optionalText(contactField));
        statement.setString(6, optionalText(talentAgencyField));
        statement.setBoolean(7, availableCheckBox.isSelected());
    }

    private void addTalent()
    {
        if (getSelectedModelRow() >= 0)
        {
            JOptionPane.showMessageDialog(this, "Clear the form before adding a new talent.");
            return;
        }
        saveTalent(false);
    }

    private void updateTalent()
    {
        if (getSelectedModelRow() < 0)
        {
            JOptionPane.showMessageDialog(this, "Select a talent to update.");
            return;
        }
        saveTalent(true);
    }

    private void saveTalent(boolean update)
    {
        Date birthDate;
        try
        {
            birthDate = validateForm();
        } catch (IllegalArgumentException exception)
        {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "Invalid Input", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String sql = update
                ? "UPDATE talent SET last_name=?, first_name=?, gender=?, birth_date=?, " +
                  "contact_number=?, talent_agency=?, available=? WHERE talent_id=?"
                : "INSERT INTO talent (last_name, first_name, gender, birth_date, " +
                  "contact_number, talent_agency, available) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql))
        {
            setTalentParameters(statement, birthDate);
            if (update)
            {
                statement.setInt(8, (Integer) tableModel.getValueAt(getSelectedModelRow(), 0));
            }
            int affected = statement.executeUpdate();
            if (affected > 0)
            {
                JOptionPane.showMessageDialog(this, update ? "Talent updated." : "Talent added.");
            } else
            {
                JOptionPane.showMessageDialog(this, "No rows changed. The record may be unchanged or missing.");
            }
            applyFilter();
        } catch (SQLException exception)
        {
            showDatabaseError(update ? "Unable to update talent." : "Unable to add talent.", exception);
        }
    }

    private void deleteTalent()
    {
        int row = getSelectedModelRow();
        if (row < 0)
        {
            JOptionPane.showMessageDialog(this, "Select a talent to delete.");
            return;
        }
        int id = (Integer) tableModel.getValueAt(row, 0);
        int choice = JOptionPane.showConfirmDialog(this,
                "Delete " + cellText(row, 2) + " " + cellText(row, 1) + " (ID: " + id + ")?",
                "Confirm Deletion", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) return;
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "DELETE FROM talent WHERE talent_id=?"))
        {
            statement.setInt(1, id);
            int affected = statement.executeUpdate();
            JOptionPane.showMessageDialog(this, affected > 0
                    ? "Talent deleted." : "Talent record no longer exists.");
            applyFilter();
        } catch (SQLException exception)
        {
            if (exception.getErrorCode() == 1451)
            {
                JOptionPane.showMessageDialog(this,
                        "Cannot delete this talent because existing records (such as auditions) reference it.",
                        "Deletion Restricted", JOptionPane.WARNING_MESSAGE);
            } else
            {
                showDatabaseError("Unable to delete talent.", exception);
            }
        }
    }

    private void showDatabaseError(String message, SQLException exception) 
    {
        JOptionPane.showMessageDialog(this, message + "\n" + exception.getMessage(),
                "Database Error", JOptionPane.ERROR_MESSAGE);
    }
}
