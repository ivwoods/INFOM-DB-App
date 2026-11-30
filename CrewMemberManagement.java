package reeltunes;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.*;

public class CrewMemberManagement extends JPanel {

    private JTextField txtLastName, txtFirstName, txtPosition;
    private JTextField txtDailyRate, txtContact;

    private JComboBox<String> cmbDepartment;
    private JComboBox<String> cmbActive;
    private JComboBox<String> cmbFilterDepartment;
    private JComboBox<String> cmbFilterStatus;

    private JTable table;
    private DefaultTableModel model;

    public CrewMemberManagement() {

        setLayout(new BorderLayout(10, 10));

        // ================= FORM =================

        JPanel form = new JPanel(new GridLayout(4, 4, 8, 8));
        form.setBorder(BorderFactory.createTitledBorder(
            "Crew Member Information"));

        txtLastName = new JTextField();
        txtFirstName = new JTextField();
        txtPosition = new JTextField();
        txtDailyRate = new JTextField();
        txtContact = new JTextField();

        cmbDepartment = new JComboBox<>(new String[]{
            "camera", "sound", "lighting", "art", "makeup"
        });

        cmbActive = new JComboBox<>(new String[]{
            "Active", "Inactive"
        });

        form.add(new JLabel("Last Name:"));
        form.add(txtLastName);

        form.add(new JLabel("First Name:"));
        form.add(txtFirstName);

        form.add(new JLabel("Department:"));
        form.add(cmbDepartment);

        form.add(new JLabel("Position:"));
        form.add(txtPosition);

        form.add(new JLabel("Daily Rate:"));
        form.add(txtDailyRate);

        form.add(new JLabel("Contact Number:"));
        form.add(txtContact);

        form.add(new JLabel("Status:"));
        form.add(cmbActive);

        JButton btnAdd = new JButton("Add");
        JButton btnUpdate = new JButton("Update");
        JButton btnDelete = new JButton("Delete");
        JButton btnClear = new JButton("Clear");

        form.add(btnAdd);
        form.add(btnUpdate);
        form.add(btnDelete);
        form.add(btnClear);

        // ================= FILTERS =================

        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));

        cmbFilterDepartment = new JComboBox<>(new String[]{
            "All Departments", "camera", "sound",
            "lighting", "art", "makeup"
        });

        cmbFilterStatus = new JComboBox<>(new String[]{
            "All Status", "Active", "Inactive"
        });

        JButton btnFilter = new JButton("Apply Filter");
        JButton btnRefresh = new JButton("Refresh");

        filterPanel.add(new JLabel("Department:"));
        filterPanel.add(cmbFilterDepartment);

        filterPanel.add(new JLabel("Status:"));
        filterPanel.add(cmbFilterStatus);

        filterPanel.add(btnFilter);
        filterPanel.add(btnRefresh);

        // ================= TABLE =================

        model = new DefaultTableModel(
            new String[]{
                "Crew ID", "Last Name", "First Name",
                "Department", "Position", "Daily Rate",
                "Contact Number", "Status"
            }, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);

        JScrollPane scrollPane = new JScrollPane(table);

        JPanel topPanel = new JPanel(new BorderLayout(5, 5));
        topPanel.add(form, BorderLayout.CENTER);
        topPanel.add(filterPanel, BorderLayout.SOUTH);

        add(topPanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);

        // ================= BUTTON ACTIONS =================

        btnAdd.addActionListener(e -> addCrewMember());
        btnUpdate.addActionListener(e -> updateCrewMember());
        btnDelete.addActionListener(e -> deleteCrewMember());
        btnClear.addActionListener(e -> clearFields());

        btnFilter.addActionListener(e -> loadCrewMembers());

        btnRefresh.addActionListener(e -> {
            cmbFilterDepartment.setSelectedIndex(0);
            cmbFilterStatus.setSelectedIndex(0);
            loadCrewMembers();
        });

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                fillFields();
            }
        });

        loadCrewMembers();
    }

    // ================= GET SELECTED MODEL ROW =================

    private int getSelectedModelRow() {

        int selectedRow = table.getSelectedRow();

        if (selectedRow == -1) {
            return -1;
        }

        return table.convertRowIndexToModel(selectedRow);
    }

    // ================= LOAD RECORDS =================

    private void loadCrewMembers() {

        model.setRowCount(0);

        StringBuilder sql = new StringBuilder(
            "SELECT crew_id, last_name, first_name, department, " +
            "position, daily_rate, contact_number, active " +
            "FROM crew_member WHERE 1=1"
        );

        String department =
            (String) cmbFilterDepartment.getSelectedItem();

        String status =
            (String) cmbFilterStatus.getSelectedItem();

        if (!"All Departments".equals(department)) {
            sql.append(" AND department = ?");
        }

        if (!"All Status".equals(status)) {
            sql.append(" AND active = ?");
        }

        sql.append(" ORDER BY crew_id");

        try (Connection conn = DBConnection.getConnection()) {

            if (conn == null) {
                throw new SQLException("Database connection is unavailable.");
            }

            try (PreparedStatement pst =
                    conn.prepareStatement(sql.toString())) {

                int index = 1;

                if (!"All Departments".equals(department)) {
                    pst.setString(index++, department);
                }

                if (!"All Status".equals(status)) {
                    pst.setBoolean(index++,
                        "Active".equals(status));
                }

                try (ResultSet rs = pst.executeQuery()) {

                    while (rs.next()) {

                        model.addRow(new Object[]{
                            rs.getInt("crew_id"),
                            rs.getString("last_name"),
                            rs.getString("first_name"),
                            rs.getString("department"),
                            rs.getString("position"),
                            rs.getBigDecimal("daily_rate"),
                            rs.getString("contact_number"),
                            rs.getBoolean("active")
                                ? "Active" : "Inactive"
                        });
                    }
                }
            }

        } catch (SQLException ex) {
            showError(ex);
        }
    }

    // ================= ADD CREW MEMBER =================

    private void addCrewMember() {

        if (!validateFields()) {
            return;
        }

        String sql =
            "INSERT INTO crew_member " +
            "(last_name, first_name, department, position, " +
            "daily_rate, contact_number, active) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection()) {

            if (conn == null) {
                throw new SQLException("Database connection is unavailable.");
            }

            try (PreparedStatement pst = conn.prepareStatement(sql)) {

                setCrewParameters(pst, 1);

                pst.executeUpdate();
            }

            JOptionPane.showMessageDialog(this,
                "Crew member added successfully!");

            clearFields();
            loadCrewMembers();

        } catch (SQLException ex) {
            showError(ex);
        }
    }

    // ================= UPDATE CREW MEMBER =================

    private void updateCrewMember() {

        int row = getSelectedModelRow();

        if (row == -1) {
            JOptionPane.showMessageDialog(this,
                "Please select a crew member first.");
            return;
        }

        if (!validateFields()) {
            return;
        }

        int crewId = Integer.parseInt(
            model.getValueAt(row, 0).toString());

        String sql =
            "UPDATE crew_member SET last_name=?, first_name=?, " +
            "department=?, position=?, daily_rate=?, " +
            "contact_number=?, active=? WHERE crew_id=?";

        try (Connection conn = DBConnection.getConnection()) {

            if (conn == null) {
                throw new SQLException("Database connection is unavailable.");
            }

            try (PreparedStatement pst = conn.prepareStatement(sql)) {

                setCrewParameters(pst, 1);
                pst.setInt(8, crewId);

                int affectedRows = pst.executeUpdate();

                if (affectedRows == 0) {
                    JOptionPane.showMessageDialog(this,
                        "Crew member record was not found.");
                    return;
                }
            }

            JOptionPane.showMessageDialog(this,
                "Crew member updated successfully!");

            clearFields();
            loadCrewMembers();

        } catch (SQLException ex) {
            showError(ex);
        }
    }

    // ================= SET CREW PARAMETERS =================

    private void setCrewParameters(PreparedStatement pst, int startIndex)
            throws SQLException {

        pst.setString(startIndex,
            txtLastName.getText().trim());

        pst.setString(startIndex + 1,
            txtFirstName.getText().trim());

        pst.setString(startIndex + 2,
            (String) cmbDepartment.getSelectedItem());

        pst.setString(startIndex + 3,
            txtPosition.getText().trim());

        pst.setBigDecimal(startIndex + 4,
            new BigDecimal(txtDailyRate.getText().trim()));

        String contact = txtContact.getText().trim();

        if (contact.isEmpty()) {
            pst.setNull(startIndex + 5, Types.VARCHAR);
        } else {
            pst.setString(startIndex + 5, contact);
        }

        pst.setBoolean(startIndex + 6,
            cmbActive.getSelectedIndex() == 0);
    }

    // ================= DELETE CREW MEMBER =================

    private void deleteCrewMember() {

        int row = getSelectedModelRow();

        if (row == -1) {
            JOptionPane.showMessageDialog(this,
                "Please select a crew member first.");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(
            this,
            "Are you sure you want to delete this crew member?",
            "Confirm Delete",
            JOptionPane.YES_NO_OPTION
        );

        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        int crewId = Integer.parseInt(
            model.getValueAt(row, 0).toString());

        String sql =
            "DELETE FROM crew_member WHERE crew_id = ?";

        try (Connection conn = DBConnection.getConnection()) {

            if (conn == null) {
                throw new SQLException("Database connection is unavailable.");
            }

            try (PreparedStatement pst = conn.prepareStatement(sql)) {

                pst.setInt(1, crewId);

                int affectedRows = pst.executeUpdate();

                if (affectedRows == 0) {
                    JOptionPane.showMessageDialog(this,
                        "Crew member record was not found.");
                    return;
                }
            }

            JOptionPane.showMessageDialog(this,
                "Crew member deleted successfully!");

            clearFields();
            loadCrewMembers();

        } catch (SQLException ex) {

            JOptionPane.showMessageDialog(this,
                "Unable to delete this crew member.\n" +
                "They may have existing crew assignments.\n\n" +
                ex.getMessage(),
                "Delete Error",
                JOptionPane.ERROR_MESSAGE);
        }
    }

    // ================= SELECT TABLE ROW =================

    private void fillFields() {

        int row = getSelectedModelRow();

        if (row == -1) {
            return;
        }

        txtLastName.setText(
            model.getValueAt(row, 1).toString());

        txtFirstName.setText(
            model.getValueAt(row, 2).toString());

        cmbDepartment.setSelectedItem(
            model.getValueAt(row, 3).toString());

        txtPosition.setText(
            model.getValueAt(row, 4).toString());

        txtDailyRate.setText(
            model.getValueAt(row, 5).toString());

        Object contact = model.getValueAt(row, 6);

        txtContact.setText(
            contact == null ? "" : contact.toString());

        cmbActive.setSelectedItem(
            model.getValueAt(row, 7).toString());
    }

    // ================= CLEAR FIELDS =================

    private void clearFields() {

        txtLastName.setText("");
        txtFirstName.setText("");
        txtPosition.setText("");
        txtDailyRate.setText("");
        txtContact.setText("");

        cmbDepartment.setSelectedIndex(0);
        cmbActive.setSelectedIndex(0);

        table.clearSelection();
    }

    // ================= VALIDATION =================

    private boolean validateFields() {

        String lastName = txtLastName.getText().trim();
        String firstName = txtFirstName.getText().trim();
        String position = txtPosition.getText().trim();
        String contact = txtContact.getText().trim();
        String rateText = txtDailyRate.getText().trim();

        if (lastName.isEmpty() ||
            firstName.isEmpty() ||
            position.isEmpty() ||
            rateText.isEmpty()) {

            JOptionPane.showMessageDialog(this,
                "Please complete all required fields.");
            return false;
        }

        // Validate database column lengths

        if (lastName.length() > 60 ||
            firstName.length() > 60 ||
            position.length() > 80 ||
            contact.length() > 25) {

            JOptionPane.showMessageDialog(this,
                "Input exceeds the maximum allowed length.\n" +
                "Last Name: 60 characters\n" +
                "First Name: 60 characters\n" +
                "Position: 80 characters\n" +
                "Contact Number: 25 characters");

            return false;
        }

        // Validate daily rate

        try {

            BigDecimal rate = new BigDecimal(rateText);

            if (rate.signum() < 0) {
                JOptionPane.showMessageDialog(this,
                    "Daily rate cannot be negative.");
                return false;
            }

            if (rate.scale() > 2 ||
                rate.compareTo(new BigDecimal("99999999.99")) > 0) {

                JOptionPane.showMessageDialog(this,
                    "Daily rate must have at most 2 decimal places " +
                    "and cannot exceed 99,999,999.99.");
                return false;
            }

        } catch (NumberFormatException ex) {

            JOptionPane.showMessageDialog(this,
                "Please enter a valid daily rate.");
            return false;
        }

        return true;
    }

    // ================= ERROR MESSAGE =================

    private void showError(Exception ex) {

        JOptionPane.showMessageDialog(this,
            ex.getMessage(),
            "Database Error",
            JOptionPane.ERROR_MESSAGE);
    }
}
