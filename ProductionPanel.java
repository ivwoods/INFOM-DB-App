package reeltunes;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

// Presentation tier: Production Record Management screen. 
public class ProductionPanel extends JPanel {

    private final ProductionDAO dao = new ProductionDAO();

    private final DefaultTableModel model = new DefaultTableModel(new String[] {
        "Code", "Movie Title", "Genre", "Director", "Producer",
        "Budget", "Start Date", "Target Wrap", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int row, int col) {
            return false;
        }
    };
    private final JTable table = new JTable(model);

    private final JComboBox<String> statusFilter = new JComboBox<>(Production.STATUSES);
    private final JTextField genreFilter = new JTextField(10);

    public ProductionPanel() {
        setLayout(new BorderLayout());

        // filters
        JButton byStatus = new JButton("Filter by Status");
        JButton byGenre = new JButton("Filter by Genre");
        JButton showAll = new JButton("Show All");
        byStatus.addActionListener(e -> loadByStatus());
        byGenre.addActionListener(e -> loadByGenre());
        showAll.addActionListener(e -> loadAll());

        JPanel top = new JPanel();
        top.add(new JLabel("Status:"));
        top.add(statusFilter);
        top.add(byStatus);
        top.add(new JLabel("Genre:"));
        top.add(genreFilter);
        top.add(byGenre);
        top.add(showAll);

        // record management buttons
        JButton add = new JButton("Add");
        JButton view = new JButton("View");
        JButton edit = new JButton("Edit");
        JButton delete = new JButton("Delete");
        add.addActionListener(e -> addProduction());
        view.addActionListener(e -> viewProduction());
        edit.addActionListener(e -> editProduction());
        delete.addActionListener(e -> deleteProduction());

        JPanel bottom = new JPanel();
        bottom.add(add);
        bottom.add(view);
        bottom.add(edit);
        bottom.add(delete);

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        loadAll();
    }

    // List/Filter

    private void loadAll() {
        try {
            show(dao.getAll());
        } catch (SQLException e) {
            error(e);
        }
    }

    private void loadByStatus() {
        try {
            show(dao.filterByStatus((String) statusFilter.getSelectedItem()));
        } catch (SQLException e) {
            error(e);
        }
    }

    private void loadByGenre() {
        try {
            show(dao.filterByGenre(genreFilter.getText().trim()));
        } catch (SQLException e) {
            error(e);
        }
    }

    private void show(List<Production> list) {
        model.setRowCount(0);
        for (Production p : list) {
            model.addRow(new Object[] {
                p.getProductionCode(), p.getMovieTitle(), p.getGenre(), p.getDirector(),
                p.getProducer(), p.getBudget(), p.getStartDate(), p.getTargetWrapDate(),
                p.getStatus()});
        }
    }

    // Add

    private void addProduction() {
        try {
            List<String> crew = dao.getActiveCrew();
            ProductionForm form = new ProductionForm(null);

            // first shooting schedule + crew 
            JTextField scene = new JTextField("1");
            JTextField shootDate = new JTextField("YYYY-MM-DD");
            JTextField callTime = new JTextField("07:00");
            JTextField location = new JTextField();
            JList<String> crewList = new JList<>(crew.toArray(new String[0]));
            form.panel.add(new JLabel("--- First shooting schedule ---"));
            form.panel.add(new JLabel(""));
            form.panel.add(new JLabel("Scene number:"));
            form.panel.add(scene);
            form.panel.add(new JLabel("Shoot date (YYYY-MM-DD):"));
            form.panel.add(shootDate);
            form.panel.add(new JLabel("Call time (HH:MM):"));
            form.panel.add(callTime);
            form.panel.add(new JLabel("Location:"));
            form.panel.add(location);

            // the crew list goes below the grid so it can be taller than one row
            crewList.setVisibleRowCount(5);
            JPanel addPanel = new JPanel(new BorderLayout(5, 5));
            addPanel.add(form.panel, BorderLayout.NORTH);
            addPanel.add(new JLabel("Crew for this schedule (Ctrl+click to pick more than one):"),
                         BorderLayout.CENTER);
            addPanel.add(new JScrollPane(crewList), BorderLayout.SOUTH);

            while (true) {
                int choice = JOptionPane.showConfirmDialog(this, addPanel, "Add Production",
                                                           JOptionPane.OK_CANCEL_OPTION);
                if (choice != JOptionPane.OK_OPTION) return;
                try {
                    Production p = form.read();
                    if (dao.getByCode(p.getProductionCode()) != null) {
                        throw new IllegalArgumentException("That production code already exists.");
                    }
                    if (location.getText().trim().isEmpty()) {
                        throw new IllegalArgumentException("Location is required.");
                    }
                    List<Integer> crewIds = new ArrayList<>();
                    for (String c : crewList.getSelectedValuesList()) {
                        crewIds.add(Integer.parseInt(c.substring(0, c.indexOf(" - "))));
                    }
                    if (crewIds.isEmpty()) {
                        throw new IllegalArgumentException("Select at least one crew member.");
                    }
                    dao.add(p, Integer.parseInt(scene.getText().trim()),
                            LocalDate.parse(shootDate.getText().trim()),
                            LocalTime.parse(callTime.getText().trim()),
                            location.getText().trim(), crewIds);
                    JOptionPane.showMessageDialog(this, "Production added.");
                    loadAll();
                    return;
                } catch (IllegalArgumentException | java.time.DateTimeException e) {
                    // bad input: show the problem and reopen the form
                    JOptionPane.showMessageDialog(this, "Invalid input: " + e.getMessage());
                }
            }
        } catch (SQLException e) {
            error(e);
        }
    }

    // View/Edit/Delete

    private void viewProduction() {
        try {
            Production p = selected();
            if (p == null) return;
            JOptionPane.showMessageDialog(this,
                "Production code: " + p.getProductionCode()
              + "\nMovie title: " + p.getMovieTitle()
              + "\nGenre: " + p.getGenre()
              + "\nDirector: " + p.getDirector()
              + "\nProducer: " + p.getProducer()
              + "\nBudget: " + p.getBudget()
              + "\nStart date: " + p.getStartDate()
              + "\nTarget wrap date: " + p.getTargetWrapDate()
              + "\nStatus: " + p.getStatus(),
                "View Production", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException e) {
            error(e);
        }
    }

    private void editProduction() {
        try {
            Production p = selected();
            if (p == null) return;
            ProductionForm form = new ProductionForm(p);
            while (true) {
                int choice = JOptionPane.showConfirmDialog(this, form.panel, "Edit Production",
                                                           JOptionPane.OK_CANCEL_OPTION);
                if (choice != JOptionPane.OK_OPTION) return;
                try {
                    dao.update(form.read());
                    JOptionPane.showMessageDialog(this, "Production updated.");
                    loadAll();
                    return;
                } catch (IllegalArgumentException | java.time.DateTimeException e) {
                    JOptionPane.showMessageDialog(this, "Invalid input: " + e.getMessage());
                }
            }
        } catch (SQLException e) {
            error(e);
        }
    }

    private void deleteProduction() {
        try {
            Production p = selected();
            if (p == null) return;
            int choice = JOptionPane.showConfirmDialog(this,
                "Delete " + p.getProductionCode() + "?\n"
              + "Its shooting schedules, crew assignments, prop usage and auditions will also be deleted.",
                "Delete Production", JOptionPane.YES_NO_OPTION);
            if (choice != JOptionPane.YES_OPTION) return;
            dao.delete(p.getProductionCode());
            JOptionPane.showMessageDialog(this, "Production deleted.");
            loadAll();
        } catch (SQLException e) {
            error(e);
        }
    }

    // The production selected in the table, read fresh from the database. 
    private Production selected() throws SQLException {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a production in the table first.");
            return null;
        }
        return dao.getByCode((String) model.getValueAt(row, 0));
    }

    private void error(SQLException e) {
        JOptionPane.showMessageDialog(this, "Database error: " + e.getMessage(),
                                      "Error", JOptionPane.ERROR_MESSAGE);
    }

    // The production form (used by Add and Edit)

    private static class ProductionForm {
        final JPanel panel = new JPanel(new GridLayout(0, 2, 5, 5));
        final JTextField code = new JTextField();
        final JTextField title = new JTextField();
        final JTextField genre = new JTextField();
        final JTextField director = new JTextField();
        final JTextField producer = new JTextField();
        final JTextField budget = new JTextField();
        final JTextField start = new JTextField("YYYY-MM-DD");
        final JTextField wrap = new JTextField("YYYY-MM-DD");
        final JComboBox<String> status = new JComboBox<>(Production.STATUSES);

        ProductionForm(Production p) {
            if (p != null) {   // Edit: fill in current values; the code (primary key) is locked
                code.setText(p.getProductionCode());
                code.setEditable(false);
                title.setText(p.getMovieTitle());
                genre.setText(p.getGenre());
                director.setText(p.getDirector());
                producer.setText(p.getProducer());
                budget.setText(p.getBudget().toPlainString());
                start.setText(p.getStartDate().toString());
                wrap.setText(p.getTargetWrapDate().toString());
                status.setSelectedItem(p.getStatus());
            }
            panel.add(new JLabel("Production code:"));
            panel.add(code);
            panel.add(new JLabel("Movie title:"));
            panel.add(title);
            panel.add(new JLabel("Genre:"));
            panel.add(genre);
            panel.add(new JLabel("Director:"));
            panel.add(director);
            panel.add(new JLabel("Producer:"));
            panel.add(producer);
            panel.add(new JLabel("Budget:"));
            panel.add(budget);
            panel.add(new JLabel("Start date (YYYY-MM-DD):"));
            panel.add(start);
            panel.add(new JLabel("Target wrap date (YYYY-MM-DD):"));
            panel.add(wrap);
            panel.add(new JLabel("Status:"));
            panel.add(status);
        }

        // Reads and checks the fields. Throws an exception with a message if something is wrong.
        Production read() {
            String[] required = {code.getText(), title.getText(), genre.getText(),
                                 director.getText(), producer.getText(), budget.getText()};
            for (String s : required) {
                if (s.trim().isEmpty()) {
                    throw new IllegalArgumentException("All fields are required.");
                }
            }
            BigDecimal b;
            try {
                b = new BigDecimal(budget.getText().trim());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Budget must be a number, e.g. 2500000.");
            }
            if (b.signum() < 0) {
                throw new IllegalArgumentException("Budget can't be negative.");
            }
            LocalDate s = LocalDate.parse(start.getText().trim());
            LocalDate w = LocalDate.parse(wrap.getText().trim());
            if (w.isBefore(s)) {
                throw new IllegalArgumentException("Target wrap date can't be before the start date.");
            }
            return new Production(code.getText().trim().toUpperCase(), title.getText().trim(),
                genre.getText().trim(), director.getText().trim(), producer.getText().trim(),
                b, s, w, (String) status.getSelectedItem());
        }
    }
}
