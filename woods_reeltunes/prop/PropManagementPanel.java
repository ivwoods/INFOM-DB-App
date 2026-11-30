package com.reeltunes.prop;

import com.reeltunes.db.DBConnection;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** CRUD and category/condition filtering for the group's current prop table. */
public class PropManagementPanel extends JPanel {
    private final JTextField codeField = new JTextField(10);
    private final JTextField nameField = new JTextField(14);
    private final JTextField locationField = new JTextField(16);
    private final JTextField costField = new JTextField(9);

    private final JComboBox<String> categoryBox = new JComboBox<>(new String[]{
            "furniture", "weapon", "costume", "vehicle", "set dressing"
    });
    private final JComboBox<String> conditionBox = new JComboBox<>(new String[]{
            "good", "needs repair", "damaged"
    });
    private final JComboBox<String> filterTypeBox = new JComboBox<>(new String[]{
            "All", "Category", "Condition"
    });
    private final JComboBox<String> filterValueBox = new JComboBox<>();

    private final DefaultTableModel tableModel = new DefaultTableModel(new Object[]{
            "Prop Code", "Prop Name", "Category", "Condition", "Storage Location", "Rental Cost/Day"
    }, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable propTable = new JTable(tableModel);

    public PropManagementPanel() {
        setLayout(new BorderLayout(8, 8));
        add(buildForm(), BorderLayout.NORTH);
        add(new JScrollPane(propTable), BorderLayout.CENTER);
        add(buildFilterPanel(), BorderLayout.SOUTH);

        filterTypeBox.addActionListener(e -> updateFilterValues());
        propTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && propTable.getSelectedRow() >= 0) {
                fillFormFromSelectedRow();
            }
        });
        updateFilterValues();
        loadAllProps();
    }

    private JPanel buildForm() {
        JPanel panel = new JPanel(new GridLayout(0, 4, 6, 6));
        panel.setBorder(BorderFactory.createTitledBorder("Prop Record Details"));
        addField(panel, "Prop Code", codeField);
        addField(panel, "Prop Name", nameField);
        addField(panel, "Category", categoryBox);
        addField(panel, "Condition", conditionBox);
        addField(panel, "Storage Location", locationField);
        addField(panel, "Rental Cost Per Day", costField);

        JButton addButton = new JButton("Add");
        JButton updateButton = new JButton("Update");
        JButton deleteButton = new JButton("Delete");
        JButton clearButton = new JButton("Clear");
        panel.add(addButton);
        panel.add(updateButton);
        panel.add(deleteButton);
        panel.add(clearButton);

        addButton.addActionListener(e -> addProp());
        updateButton.addActionListener(e -> updateProp());
        deleteButton.addActionListener(e -> deleteProp());
        clearButton.addActionListener(e -> clearForm());
        return panel;
    }

    private JPanel buildFilterPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton applyButton = new JButton("Apply Filter");
        JButton showAllButton = new JButton("Show All");
        JButton refreshButton = new JButton("Refresh");
        panel.add(new JLabel("Filter:"));
        panel.add(filterTypeBox);
        panel.add(filterValueBox);
        panel.add(applyButton);
        panel.add(showAllButton);
        panel.add(refreshButton);
        applyButton.addActionListener(e -> applyFilter());
        showAllButton.addActionListener(e -> loadAllProps());
        refreshButton.addActionListener(e -> loadAllProps());
        return panel;
    }

    private void addField(JPanel panel, String label, Component component) {
        panel.add(new JLabel(label));
        panel.add(component);
    }

    private void updateFilterValues() {
        filterValueBox.removeAllItems();
        String selected = (String) filterTypeBox.getSelectedItem();
        String[] values;
        if ("Category".equals(selected)) {
            values = new String[]{"furniture", "weapon", "costume", "vehicle", "set dressing"};
        } else if ("Condition".equals(selected)) {
            values = new String[]{"good", "needs repair", "damaged"};
        } else {
            values = new String[0];
        }
        for (String value : values) {
            filterValueBox.addItem(value);
        }
        filterValueBox.setEnabled(!"All".equals(selected));
    }

    private void loadAllProps() {
        loadProps("SELECT prop_code, prop_name, category, prop_condition, storage_location, " +
                "rental_cost_per_day FROM prop ORDER BY prop_code", null);
    }

    private void applyFilter() {
        String selected = (String) filterTypeBox.getSelectedItem();
        if ("All".equals(selected)) {
            loadAllProps();
            return;
        }
        String column = "Category".equals(selected) ? "category" : "prop_condition";
        loadProps("SELECT prop_code, prop_name, category, prop_condition, storage_location, " +
                "rental_cost_per_day FROM prop WHERE " + column + "=? ORDER BY prop_code",
                (String) filterValueBox.getSelectedItem());
    }

    private void loadProps(String sql, String filterValue) {
        tableModel.setRowCount(0);
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (filterValue != null) {
                statement.setString(1, filterValue);
            }
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    tableModel.addRow(new Object[]{
                            result.getString("prop_code"),
                            result.getString("prop_name"),
                            result.getString("category"),
                            result.getString("prop_condition"),
                            result.getString("storage_location"),
                            result.getBigDecimal("rental_cost_per_day")
                    });
                }
            }
        } catch (SQLException exception) {
            showDatabaseError("Unable to load prop records.", exception);
        }
    }

    private boolean validateForm() {
        String code = codeField.getText().trim();
        String name = nameField.getText().trim();
        String location = locationField.getText().trim();
        String costText = costField.getText().trim();

        if (code.isEmpty() || name.isEmpty() || location.isEmpty() || costText.isEmpty()) {
            showMessage("Complete all fields.", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        if (code.length() > 20 || name.length() > 100 || location.length() > 120) {
            showMessage("Check field lengths: Prop Code (20), Prop Name (100), Storage Location (120) characters maximum.",
                    JOptionPane.WARNING_MESSAGE);
            return false;
        }
        try {
            BigDecimal cost = new BigDecimal(costText);
            if (cost.compareTo(BigDecimal.ZERO) < 0) {
                showMessage("Rental cost cannot be negative.", JOptionPane.WARNING_MESSAGE);
                return false;
            }
            if (cost.scale() > 2 || cost.precision() > 10) {
                showMessage("Rental cost must fit DECIMAL(10,2). Use at most 2 decimal places.",
                        JOptionPane.WARNING_MESSAGE);
                return false;
            }
        } catch (NumberFormatException exception) {
            showMessage("Rental cost must be a valid number.", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        return true;
    }

    private void addProp() {
        if (!validateForm()) return;
        String sql = "INSERT INTO prop (prop_code, prop_name, category, prop_condition, " +
                "storage_location, rental_cost_per_day) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            setPropParameters(statement);
            statement.executeUpdate();
            showMessage("Prop record added successfully.", JOptionPane.INFORMATION_MESSAGE);
            clearForm();
            loadAllProps();
        } catch (SQLException exception) {
            showDatabaseError("Could not add prop. Check whether the prop code already exists.", exception);
        }
    }

    private void updateProp() {
        String code = codeField.getText().trim();
        if (code.isEmpty()) {
            showMessage("Select a prop record first.", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!validateForm()) return;

        String sql = "UPDATE prop SET prop_name=?, category=?, prop_condition=?, " +
                "storage_location=?, rental_cost_per_day=? WHERE prop_code=?";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, nameField.getText().trim());
            statement.setString(2, (String) categoryBox.getSelectedItem());
            statement.setString(3, (String) conditionBox.getSelectedItem());
            statement.setString(4, locationField.getText().trim());
            statement.setBigDecimal(5, new BigDecimal(costField.getText().trim()));
            statement.setString(6, code);
            int updated = statement.executeUpdate();
            showMessage(updated > 0 ? "Prop record updated successfully." : "No matching prop record found.",
                    JOptionPane.INFORMATION_MESSAGE);
            loadAllProps();
        } catch (SQLException exception) {
            showDatabaseError("Could not update prop record.", exception);
        }
    }

    // Used by INSERT; the update statement has a different parameter order.
    private void setPropParameters(PreparedStatement statement) throws SQLException {
        statement.setString(1, codeField.getText().trim());
        statement.setString(2, nameField.getText().trim());
        statement.setString(3, (String) categoryBox.getSelectedItem());
        statement.setString(4, (String) conditionBox.getSelectedItem());
        statement.setString(5, locationField.getText().trim());
        statement.setBigDecimal(6, new BigDecimal(costField.getText().trim()));
    }

    private void deleteProp() {
        String code = codeField.getText().trim();
        if (code.isEmpty()) {
            showMessage("Select a prop record first.", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this, "Delete prop " + code + "?", "Confirm Delete",
                JOptionPane.YES_NO_OPTION);
        if (choice != JOptionPane.YES_OPTION) return;

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "DELETE FROM prop WHERE prop_code=?")) {
            statement.setString(1, code);
            int deleted = statement.executeUpdate();
            showMessage(deleted > 0 ? "Prop record deleted." : "No matching prop record found.",
                    JOptionPane.INFORMATION_MESSAGE);
            clearForm();
            loadAllProps();
        } catch (SQLException exception) {
            showDatabaseError("Cannot delete this prop. It may already be referenced in prop_usage.", exception);
        }
    }

    private void fillFormFromSelectedRow() {
        int row = propTable.getSelectedRow();
        if (row < 0) return;
        codeField.setText(tableModel.getValueAt(row, 0).toString());
        codeField.setEditable(false);
        nameField.setText(tableModel.getValueAt(row, 1).toString());
        categoryBox.setSelectedItem(tableModel.getValueAt(row, 2).toString());
        conditionBox.setSelectedItem(tableModel.getValueAt(row, 3).toString());
        locationField.setText(tableModel.getValueAt(row, 4).toString());
        costField.setText(tableModel.getValueAt(row, 5).toString());
    }

    private void clearForm() {
        propTable.clearSelection();
        codeField.setText("");
        codeField.setEditable(true);
        nameField.setText("");
        locationField.setText("");
        costField.setText("");
        categoryBox.setSelectedIndex(0);
        conditionBox.setSelectedIndex(0);
    }

    private void showMessage(String message, int messageType) {
        JOptionPane.showMessageDialog(this, message, "Prop Record Management", messageType);
    }

    private void showDatabaseError(String message, SQLException exception) {
        JOptionPane.showMessageDialog(this, message + "\n" + exception.getMessage(),
                "Database Error", JOptionPane.ERROR_MESSAGE);
    }
}
