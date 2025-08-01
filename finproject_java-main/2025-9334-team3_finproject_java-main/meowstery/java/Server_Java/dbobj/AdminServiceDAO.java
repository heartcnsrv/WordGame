package Server_Java.dbobj;

import Server_Java.dbconnection.DBConnect;
import service.AlreadyExists;
import service.NotFound;
import service.PlayerAccount;

import java.sql.*;
import java.util.ArrayList;

public class AdminServiceDAO {

    public static void createPlayer(String username, String password) throws AlreadyExists {
        String checkQuery = "SELECT * FROM PlayerAccount WHERE username = ?";
        String insertQuery = "INSERT INTO PlayerAccount (username, password) VALUES (?, ?)";

        try (Connection conn = DBConnect.getConnection();
             PreparedStatement checkStmt = conn.prepareStatement(checkQuery)) {

            checkStmt.setString(1, username);
            ResultSet rs = checkStmt.executeQuery();
            if (rs.next()) {
                throw new AlreadyExists("Player already exists");
            }

            try (PreparedStatement insertStmt = conn.prepareStatement(insertQuery)) {
                insertStmt.setString(1, username);
                insertStmt.setString(2, password);
                insertStmt.executeUpdate();
            }

        } catch (SQLException e) {
            throw new AlreadyExists("Error creating player: " + e.getMessage());
        }
    }

    public static void removePlayer(String username) throws NotFound {
        String deleteQuery = "DELETE FROM PlayerAccount WHERE username = ?";

        try (Connection conn = DBConnect.getConnection();
             PreparedStatement stmt = conn.prepareStatement(deleteQuery)) {

            stmt.setString(1, username);
            int affectedRows = stmt.executeUpdate();
            if (affectedRows == 0) {
                throw new NotFound("Player not found");
            }

        } catch (SQLException e) {
            throw new NotFound("Error removing player: " + e.getMessage());
        }
    }

    public static void updatePlayer(String oldUsername, String newUsername, String newPassword)
            throws NotFound, AlreadyExists {

        String checkExist = "SELECT * FROM PlayerAccount WHERE username = ?";
        String updateQuery = "UPDATE PlayerAccount SET username = ?, password = ? WHERE username = ?";

        try (Connection conn = DBConnect.getConnection()) {

            try (PreparedStatement checkNew = conn.prepareStatement(checkExist)) {
                checkNew.setString(1, newUsername);
                ResultSet rs = checkNew.executeQuery();
                if (rs.next() && !oldUsername.equals(newUsername)) {
                    throw new AlreadyExists("New username already exists.");
                }
            }

            try (PreparedStatement updateStmt = conn.prepareStatement(updateQuery)) {
                updateStmt.setString(1, newUsername);
                updateStmt.setString(2, newPassword);
                updateStmt.setString(3, oldUsername);
                int affected = updateStmt.executeUpdate();
                if (affected == 0) {
                    throw new NotFound("Player not found");
                }
            }

        } catch (SQLException e) {
            throw new NotFound("Error updating player: " + e.getMessage());
        }
    }

    public static PlayerAccount[] searchPlayer(String keyword) {
        String searchQuery = "SELECT * FROM PlayerAccount WHERE username LIKE ?";
        ArrayList<PlayerAccount> players = new ArrayList<>();

        try (Connection conn = DBConnect.getConnection();
             PreparedStatement stmt = conn.prepareStatement(searchQuery)) {

            stmt.setString(1, "%" + keyword + "%");
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                PlayerAccount player = new PlayerAccount();
                player.playerId = rs.getInt("playerId");
                player.username = rs.getString("username");
                player.password = rs.getString("password");
                player.wins = rs.getShort("wins");
                player.isLoggedIn = rs.getBoolean("isLoggedIn");

                players.add(player);
            }

        } catch (SQLException e) {
            e.printStackTrace(); // Consider logging instead in production
        }

        return players.toArray(new PlayerAccount[0]);
    }


    // Only keep these correct versions of the methods
    public boolean updateWaitTime(short seconds) {
        return updateConfig("waitTimeInSeconds", seconds);
    }

    public boolean updateRoundTime(short seconds) {
        return updateConfig("roundTimeInSeconds", seconds);
    }

    public static short getWaitTime() {
        return getConfig("waitTimeInSeconds");
    }

    public static short getRoundTime() {
        return getConfig("roundTimeInSeconds");
    }

    /**
     * Get a game setting from the database
     * @param configName Name of the configuration setting
     * @return The value as a short
     */
    private static short getConfig(String configName) {
        String query = "SELECT " + configName + " FROM gameconfiguration WHERE id = 1";
        
        try (Connection conn = DBConnect.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return rs.getShort(configName);
            }
        } catch (SQLException e) {
            System.err.println("[AdminServiceDAO] Error getting config: " + e.getMessage());
        }
        
        // Default values
        if ("waitTimeInSeconds".equals(configName)) {
            return 10; // Default wait time is 10 seconds
        } else if ("roundTimeInSeconds".equals(configName)) {
            return 30; // Default round time is 30 seconds
        }
        
        return 0; // Default fallback
    }
    
    /**
     * Update a game setting in the database
     * @param configName Name of the configuration setting
     * @param value The new value
     * @return True if the update was successful
     */
    private boolean updateConfig(String configName, short value) {
        String query = "UPDATE gameconfiguration SET " + configName + " = ? WHERE id = 1";
        
        try (Connection conn = DBConnect.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setShort(1, value);
            
            int rowsAffected = stmt.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException e) {
            System.err.println("[AdminServiceDAO] Error updating config: " + e.getMessage());
            return false;
        }
    }

    public static void resetWaitingSessionsStartTime() {
        String query = "UPDATE gameservice SET startTime = CURRENT_TIMESTAMP WHERE gameState = 'WAITING'";
        try (Connection conn = DBConnect.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[AdminServiceDAO] Error resetting startTime for waiting sessions: " + e.getMessage());
        }
    }
}
