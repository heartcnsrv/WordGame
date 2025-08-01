package Server_Java.dbconnection;

import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class DBConnect {

    // Database connection credentials
    private static String DB_URL;
    private static String DB_USER;
    private static String DB_PASSWORD;

    static {
        try {
            // Load the credentials from the properties file
            loadProperties();
            // Load the JDBC driver
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Load database credentials from the properties file.
     */
    private static void loadProperties() {
        Properties properties = new Properties();
        try (FileInputStream inputStream = new FileInputStream("meowsterydb.properties")) {
            // Load the properties from the file
            properties.load(inputStream);

            // Assign properties to the corresponding variables
            DB_URL = properties.getProperty("db.url");
            DB_USER = properties.getProperty("db.user");
            DB_PASSWORD = properties.getProperty("db.password");
        } catch (IOException e) {
            System.err.println("Error loading database credentials.");
            e.printStackTrace();
        }
    }

    /**
     * Always returns a new connection.
     *
     * @return Connection object
     * @throws SQLException if the connection fails
     */
    public static Connection getConnection() throws SQLException {
        try {
            Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
            System.out.println("Database connection established.");
            return conn;
        } catch (SQLException e) {
            System.err.println("Error establishing database connection.");
            throw e;
        }
    }
}
