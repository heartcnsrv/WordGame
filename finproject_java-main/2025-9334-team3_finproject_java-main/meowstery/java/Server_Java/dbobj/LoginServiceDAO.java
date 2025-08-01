package Server_Java.dbobj;

import Server_Java.dbconnection.DBConnect;
import service.InvalidCredentials;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class LoginServiceDAO {

    /**
     * Validates the username and password against the given table.
     *
     * @param username The username to check
     * @param password The password to check
     * @param table    Either "players" or "admins"
     * @throws InvalidCredentials If credentials are invalid
     */
    public static void validateCredentials(String username, String password, String table) throws InvalidCredentials {
        // Convert table name to match schema
        String actualTable = table.equals("admins") ? "AdminAccount"
                : table.equals("players") ? "PlayerAccount" : table;

        String query = "SELECT * FROM " + actualTable + " WHERE username = ? AND password = ?";

        try (Connection conn = DBConnect.getConnection();
                PreparedStatement stmt = conn.prepareStatement(query)) {

            stmt.setString(1, username);
            stmt.setString(2, password);

            ResultSet rs = stmt.executeQuery();
            if (!rs.next()) {
                throw new InvalidCredentials("Invalid credentials for " + table);
            }

        } catch (SQLException e) {
            throw new InvalidCredentials("Database error during login: " + e.getMessage());
        }
    }

    public static void updateLoginStatus(String username, boolean isLoggedIn) {
        String query = "UPDATE playeraccount SET isLoggedIn = ? WHERE username = ?";

        try (Connection conn = DBConnect.getConnection();
                PreparedStatement stmt = conn.prepareStatement(query)) {

            stmt.setBoolean(1, isLoggedIn);
            stmt.setString(2, username);
            int updated = stmt.executeUpdate();

            System.out.println("Updated login status for " + username + " to " +
                    (isLoggedIn ? "logged in" : "logged out") +
                    ". Rows affected: " + updated);

        } catch (SQLException e) {
            System.err.println("SQL error updating login status: " + e.getMessage());
            throw new RuntimeException("Failed to update login status", e);
        }
    }

    public static boolean isUserLoggedIn(String username) {
        String query = "SELECT isLoggedIn FROM playeraccount WHERE username = ?";

        try (Connection conn = DBConnect.getConnection();
                PreparedStatement stmt = conn.prepareStatement(query)) {

            stmt.setString(1, username);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return rs.getBoolean("isLoggedIn");
            }
            return false;

        } catch (SQLException e) {
            System.err.println("SQL error checking login status: " + e.getMessage());
            throw new RuntimeException("Failed to check login status", e);
        }
    }
}
