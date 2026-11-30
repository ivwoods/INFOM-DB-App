package reeltunes;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

// Data tier: opens a connection to the group's reeltunes_db database. 
public class DBConnection {

   
    private static final String URL = "jdbc:mysql://localhost:3306/reeltunes_db";
    private static final String USER = "root";
    private static final String PASSWORD = "";

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
