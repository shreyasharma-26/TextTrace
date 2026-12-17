package plagiarism.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
//hello
//hello
/**
 * STAGE 5 - JDBC. Opens connections to the MySQL database.
 *
 * JDBC (Java Database Connectivity) is the standard Java API for talking to a
 * database. The MySQL "driver" (lib/mysql-connector-j-*.jar) is the library
 * that knows how to speak MySQL; our code only uses the java.sql interfaces
 * (Connection, PreparedStatement, ResultSet), so it would work with another
 * database just by changing the URL and the driver.
 *
 * Settings come from environment variables, with defaults for a local MySQL:
 *   DB_URL       jdbc:mysql://localhost:3306/texttrace?createDatabaseIfNotExist=true
 *   DB_USER      root
 *   DB_PASSWORD  (empty)
 */
public class DatabaseManager {

    private static final String URL = env("DB_URL",
            "jdbc:mysql://localhost:3306/texttrace?createDatabaseIfNotExist=true");
    private static final String USER = env("DB_USER", "root");
    private static final String PASSWORD = env("DB_PASSWORD", "");

    // Set once in init(); read by many server threads -> volatile
    private static volatile boolean available = false;

    private DatabaseManager() {
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return (value == null || value.isBlank()) ? fallback : value;
    }

    /**
     * Called once when the server starts: checks that MySQL is reachable and
     * creates the table if it does not exist yet.
     * If MySQL is not running the server still works, only history is disabled.
     */
    public static void init() {
        String sql = "CREATE TABLE IF NOT EXISTS comparison_history ("
                + " id INT AUTO_INCREMENT PRIMARY KEY,"
                + " created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,"
                + " report_name VARCHAR(100) NOT NULL,"
                + " document_count INT NOT NULL,"
                + " document_names TEXT NOT NULL,"
                + " most_similar_pair VARCHAR(600) NOT NULL,"
                + " highest_similarity DOUBLE NOT NULL,"
                + " verdict VARCHAR(50) NOT NULL"
                + ")";
        // try-with-resources closes the Connection and Statement automatically
        try (Connection conn = getConnection(); Statement st = conn.createStatement()) {
            st.executeUpdate(sql);
            available = true;
            System.out.println(" Database: connected (" + URL + ")");
        } catch (SQLException e) {
            available = false;
            System.out.println(" Database: NOT available, history is disabled (" + e.getMessage() + ")");
        }
    }

    public static boolean isAvailable() {
        return available;
    }

    /** A new connection for each request: simple and safe with many threads. */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
