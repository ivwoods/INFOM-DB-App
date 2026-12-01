package reeltunes;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Application tier: all SQL for Production Record Management
 * and the Production Schedule Report.
 */
public class ProductionDAO {

    private static final String SELECT_ALL = "SELECT * FROM production";

    // ADD

    /**
     * Adds a production with its first shooting schedule and crew.
     * Professor's rules: every production must have a schedule, and every
     * schedule must have crew. All inserts run in ONE transaction, so if one
     * fails, rollback() undoes the others.
     */
    public void add(Production p, int sceneNumber, LocalDate shootDate, LocalTime callTime,
                    String location, List<Integer> crewIds) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // 1. the production
                PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO production VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)");
                ps.setString(1, p.getProductionCode());
                ps.setString(2, p.getMovieTitle());
                ps.setString(3, p.getGenre());
                ps.setString(4, p.getDirector());
                ps.setString(5, p.getProducer());
                ps.setBigDecimal(6, p.getBudget());
                ps.setDate(7, Date.valueOf(p.getStartDate()));
                ps.setDate(8, Date.valueOf(p.getTargetWrapDate()));
                ps.setString(9, p.getStatus());
                ps.executeUpdate();

                // 2. its first shooting schedule (we need the new schedule_id back)
                ps = conn.prepareStatement(
                    "INSERT INTO shooting_schedule (production_code, scene_number, shoot_date, "
                  + "call_time, location, status) VALUES (?, ?, ?, ?, ?, 'scheduled')",
                    Statement.RETURN_GENERATED_KEYS);
                ps.setString(1, p.getProductionCode());
                ps.setInt(2, sceneNumber);
                ps.setDate(3, Date.valueOf(shootDate));
                ps.setTime(4, Time.valueOf(callTime));
                ps.setString(5, location);
                ps.executeUpdate();
                ResultSet keys = ps.getGeneratedKeys();
                keys.next();
                int scheduleId = keys.getInt(1);

                // 3. the crew for that schedule
                ps = conn.prepareStatement(
                    "INSERT INTO crew_assignment (schedule_id, crew_id, days_worked) VALUES (?, ?, 1)");
                for (int crewId : crewIds) {
                    ps.setInt(1, scheduleId);
                    ps.setInt(2, crewId);
                    ps.executeUpdate();
                }

                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // UPDATE

    public void update(Production p) throws SQLException {
        String sql = "UPDATE production SET movie_title = ?, genre = ?, director = ?, producer = ?, "
                   + "budget = ?, start_date = ?, target_wrap_date = ?, status = ? "
                   + "WHERE production_code = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p.getMovieTitle());
            ps.setString(2, p.getGenre());
            ps.setString(3, p.getDirector());
            ps.setString(4, p.getProducer());
            ps.setBigDecimal(5, p.getBudget());
            ps.setDate(6, Date.valueOf(p.getStartDate()));
            ps.setDate(7, Date.valueOf(p.getTargetWrapDate()));
            ps.setString(8, p.getStatus());
            ps.setString(9, p.getProductionCode());
            ps.executeUpdate();
        }
    }

    // DELETE

    /**
     * Every production has schedules (and every schedule has crew), so the
     * linked rows are deleted first, children before parents, in one transaction.
     */
    public void delete(String code) throws SQLException {
        String[] steps = {
            "DELETE pu FROM prop_usage pu JOIN shooting_schedule s "
          + "ON s.schedule_id = pu.schedule_id WHERE s.production_code = ?",
            "DELETE ca FROM crew_assignment ca JOIN shooting_schedule s "
          + "ON s.schedule_id = ca.schedule_id WHERE s.production_code = ?",
            "DELETE FROM shooting_schedule WHERE production_code = ?",
            "DELETE FROM audition WHERE production_code = ?",
            "DELETE FROM production WHERE production_code = ?"
        };
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                for (String sql : steps) {
                    PreparedStatement ps = conn.prepareStatement(sql);
                    ps.setString(1, code);
                    ps.executeUpdate();
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // VIEW / LIST / FILTER

    public Production getByCode(String code) throws SQLException {
        List<Production> list = query(SELECT_ALL + " WHERE production_code = ?", code);
        return list.isEmpty() ? null : list.get(0);
    }

    public List<Production> getAll() throws SQLException {
        return query(SELECT_ALL + " ORDER BY production_code");
    }

    // Viewing production records based on status. 
    public List<Production> filterByStatus(String status) throws SQLException {
        return query(SELECT_ALL + " WHERE status = ? ORDER BY production_code", status);
    }

    // Viewing production records based on a specified genre. 
    public List<Production> filterByGenre(String genre) throws SQLException {
        return query(SELECT_ALL + " WHERE genre = ? ORDER BY production_code", genre);
    }

    // Runs a SELECT on production and turns each row into a Production object.
    private List<Production> query(String sql, String... params) throws SQLException {
        List<Production> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setString(i + 1, params[i]);
            }
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new Production(
                    rs.getString("production_code"),
                    rs.getString("movie_title"),
                    rs.getString("genre"),
                    rs.getString("director"),
                    rs.getString("producer"),
                    rs.getBigDecimal("budget"),
                    rs.getDate("start_date").toLocalDate(),
                    rs.getDate("target_wrap_date").toLocalDate(),
                    rs.getString("status")));
            }
        }
        return list;
    }

    // Active crew as "id - name (department)", for choosing crew when adding.
    public List<String> getActiveCrew() throws SQLException {
        List<String> crew = new ArrayList<>();
        String sql = "SELECT crew_id, first_name, last_name, department "
                   + "FROM crew_member WHERE active = TRUE ORDER BY crew_id";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                crew.add(rs.getInt("crew_id") + " - " + rs.getString("first_name") + " "
                       + rs.getString("last_name") + " (" + rs.getString("department") + ")");
            }
        }
        return crew;
    }

    // REPORT

    /**
     * Production Schedule Report: total shooting days, scenes scheduled and
     * scenes completed per production for a given year and month.
     * Scenes scheduled = every scene planned for that month (any status);
     * scenes remaining = scenes still marked 'scheduled' (not shot yet).
     * Only productions with shoots in that month are listed.
     * Each row: {code, title, shooting days, scenes scheduled, scenes completed, scenes remaining}
     */
    public List<Object[]> scheduleReport(int year, int month) throws SQLException {
        String sql =
            "SELECT p.production_code, p.movie_title, "
          + "       COUNT(DISTINCT CASE WHEN s.status <> 'cancelled' THEN s.shoot_date END) AS shooting_days, "
          + "       COUNT(s.schedule_id) AS scenes_scheduled, "
          + "       SUM(CASE WHEN s.status = 'completed' THEN 1 ELSE 0 END) AS scenes_completed, "
          + "       SUM(CASE WHEN s.status = 'scheduled' THEN 1 ELSE 0 END) AS scenes_remaining "
          + "FROM production p "
          + "JOIN shooting_schedule s ON s.production_code = p.production_code "
          + "WHERE YEAR(s.shoot_date) = ? AND MONTH(s.shoot_date) = ? "
          + "GROUP BY p.production_code, p.movie_title "
          + "ORDER BY p.production_code";
        List<Object[]> rows = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, year);
            ps.setInt(2, month);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                rows.add(new Object[] {
                    rs.getString("production_code"),
                    rs.getString("movie_title"),
                    rs.getInt("shooting_days"),
                    rs.getInt("scenes_scheduled"),
                    rs.getInt("scenes_completed"),
                    rs.getInt("scenes_remaining")
                });
            }
        }
        return rows;
    }
}
