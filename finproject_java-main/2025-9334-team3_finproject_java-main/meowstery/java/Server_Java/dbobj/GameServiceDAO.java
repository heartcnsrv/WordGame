package Server_Java.dbobj;

import Server_Java.dbconnection.DBConnect;
import service.GameSession;
import service.GameNotFound;
import service.NoOpponentFound;
import service.InvalidGuess;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Collections;
import java.util.UUID;

public class GameServiceDAO {

    public static boolean isPlayerInActiveGame(String username) {
        String query = "SELECT COUNT(*) as count FROM gameservice gs " +
                      "JOIN gameservice_players gsp ON gs.sessionId = gsp.sessionId " +
                      "JOIN playeraccount p ON gsp.playerId = p.playerId " +
                      "WHERE p.username = ? AND gs.gameState IN ('WAITING', 'PLAYING')";
        try (Connection conn = DBConnect.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, username);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getInt("count") > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
    
    public static void addPlayerToGame(String gameId, String username) throws NoOpponentFound {
        String countPlayersQuery = "SELECT COUNT(*) as player_count FROM gameservice_players WHERE sessionId = ?";
        String checkPlayerQuery = "SELECT COUNT(*) as player_count FROM gameservice_players gsp " +
                           "JOIN playeraccount p ON gsp.playerId = p.playerId " +
                           "WHERE gsp.sessionId = ? AND p.username = ?";
        String insertPlayerQuery = "INSERT INTO gameservice_players (sessionId, playerId) VALUES (?, (SELECT playerId FROM playeraccount WHERE username = ?))";
        String updateStatusQuery = "UPDATE gameservice SET gameState = 'PLAYING' WHERE sessionId = ?";
        try (Connection conn = DBConnect.getConnection();
             PreparedStatement countPlayersStmt = conn.prepareStatement(countPlayersQuery);
             PreparedStatement checkPlayerStmt = conn.prepareStatement(checkPlayerQuery);
             PreparedStatement insertPlayerStmt = conn.prepareStatement(insertPlayerQuery);
             PreparedStatement updateStatusStmt = conn.prepareStatement(updateStatusQuery)) {
            // Check if player is already in this session
            checkPlayerStmt.setString(1, gameId);
            checkPlayerStmt.setString(2, username);
            ResultSet playerRs = checkPlayerStmt.executeQuery();
            if (playerRs.next() && playerRs.getInt("player_count") > 0) {
                throw new NoOpponentFound("You are already in this game");
            }
            // Count current players
            countPlayersStmt.setString(1, gameId);
            ResultSet countRs = countPlayersStmt.executeQuery();
            int playerCount = 0;
            if (countRs.next()) {
                playerCount = countRs.getInt("player_count");
            }
            if (playerCount >= 5) {
                // Session is full
                throw new NoOpponentFound("Game session is full (5 players)");
            }
            // Add player to session
            insertPlayerStmt.setString(1, gameId);
            insertPlayerStmt.setString(2, username);
            insertPlayerStmt.executeUpdate();
            // If session now has 5 players, set to PLAYING
            if (playerCount + 1 == 5) {
                updateStatusStmt.setString(1, gameId);
                updateStatusStmt.executeUpdate();
            }
        } catch (SQLException e) {
            throw new NoOpponentFound("Error adding player to game: " + e.getMessage());
        }
    }
    
    public static GameSession getGameSession(String gameId) throws GameNotFound {
        String query = "SELECT gsp.playerId, p.username, gs.sessionId, gs.startTime, gs.gameState FROM gameservice gs " +
                      "JOIN gameservice_players gsp ON gs.sessionId = gsp.sessionId " +
                      "JOIN playeraccount p ON gsp.playerId = p.playerId " +
                      "WHERE gs.sessionId = ?";
        try (Connection conn = DBConnect.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, gameId);
            ResultSet rs = stmt.executeQuery();
            GameSession session = null;
            java.util.List<String> playerList = new java.util.ArrayList<>();
            while (rs.next()) {
                if (session == null) {
                    session = new GameSession();
                    session.gameId = rs.getString("sessionId");
                    session.startTime = rs.getTimestamp("startTime").toString();
                    session.sessionStatus = rs.getString("gameState");
                }
                playerList.add(rs.getString("username"));
            }
            if (session != null) {
                session.playerUsernames = playerList.toArray(new String[0]);
                return session;
            }
            throw new GameNotFound("Game session not found");
        } catch (SQLException e) {
            throw new GameNotFound("Error retrieving game session: " + e.getMessage());
        }
    }
    
    public static void updateGameStatus(String gameId, String status) {
        String query = "UPDATE gameservice SET gameState = ? WHERE sessionId = ?";
        
        try (Connection conn = DBConnect.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, status);
            stmt.setString(2, gameId);
            stmt.executeUpdate();
            
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
    
    public static void setWordForGame(String gameId, String word) {
        // First get the current round
        int currentRound = 1;
        String roundQuery = "SELECT currentRound FROM gameservice WHERE sessionId = ?";
        try (Connection conn = DBConnect.getConnection();
             PreparedStatement roundStmt = conn.prepareStatement(roundQuery)) {
            roundStmt.setString(1, gameId);
            ResultSet rs = roundStmt.executeQuery();
            if (rs.next()) {
                currentRound = rs.getInt("currentRound");
            }
            // Insert a new row into wordservice for this round (if not exists)
            Server_Java.dbobj.WordServiceDAO.setWordForGameAndRoundWithStartTime(
                getGameIdFromSessionId(gameId), currentRound);
        } catch (SQLException e) {
            System.err.println("[GameServiceDAO] Error setting word for game: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    // Helper to get gameId from sessionId
    private static long getGameIdFromSessionId(String sessionId) {
        String sql = "SELECT gameId FROM gameservice WHERE sessionId = ?";
        try (Connection conn = DBConnect.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sessionId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getLong("gameId");
            }
        } catch (SQLException e) {
            System.err.println("[GameServiceDAO] Error getting gameId from sessionId: " + e.getMessage());
        }
        return -1;
    }
    
    public static String getWordForGame(String gameId) throws GameNotFound {
        String word = Server_Java.dbobj.WordServiceDAO.getCurrentWordForGame(gameId);
        if (word == null) {
            throw new GameNotFound("No word found for game session " + gameId);
        }
        return word;
    }
 
    public static int getPlayerRoundWins(String sessionId, String username) {
    String sql = "SELECT COUNT(*) FROM wordservice ws " +
                 "JOIN gameservice gs ON ws.gameId = gs.gameId " +
                 "JOIN playeraccount p ON ws.guessedBy = p.playerId " +
                 "WHERE gs.sessionId = ? AND p.username = ? AND ws.isGuessed = 1";
    try (Connection conn = DBConnect.getConnection();
         PreparedStatement stmt = conn.prepareStatement(sql)) {
        stmt.setString(1, sessionId);
        stmt.setString(2, username);
        ResultSet rs = stmt.executeQuery();
        if (rs.next()) {
            return rs.getInt(1);
        }
    } catch (SQLException e) {
        e.printStackTrace();
    }
    return 0;
}

public static void setGameFinished(String sessionId, String winnerUsername) {
    String sql = "UPDATE gameservice SET gameState = 'FINISHED', winnerId = (SELECT playerId FROM playeraccount WHERE username = ?) WHERE sessionId = ?";
    try (Connection conn = DBConnect.getConnection();
         PreparedStatement stmt = conn.prepareStatement(sql)) {
        stmt.setString(1, winnerUsername);
        stmt.setString(2, sessionId);
        stmt.executeUpdate();
    } catch (SQLException e) {
        e.printStackTrace();
    }
}

public static void markRoundGuessed(String sessionId, int roundNumber, String username) {
    String sql = "UPDATE wordservice ws " +
                 "JOIN gameservice gs ON ws.gameId = gs.gameId " +
                 "SET ws.isGuessed = 1, ws.guessedBy = (SELECT playerId FROM playeraccount WHERE username = ?) " +
                 "WHERE gs.sessionId = ? AND ws.roundNumber = ?";
    try (Connection conn = DBConnect.getConnection();
         PreparedStatement stmt = conn.prepareStatement(sql)) {
        stmt.setString(1, username);
        stmt.setString(2, sessionId);
        stmt.setInt(3, roundNumber);
        stmt.executeUpdate();
    } catch (SQLException e) {
        e.printStackTrace();
    }
}

public static boolean isRoundGuessed(String sessionId, int roundNumber) {
    String sql = "SELECT ws.isGuessed FROM wordservice ws JOIN gameservice gs ON ws.gameId = gs.gameId WHERE gs.sessionId = ? AND ws.roundNumber = ?";
    try (Connection conn = DBConnect.getConnection();
         PreparedStatement stmt = conn.prepareStatement(sql)) {
        stmt.setString(1, sessionId);
        stmt.setInt(2, roundNumber);
        ResultSet rs = stmt.executeQuery();
        if (rs.next()) {
            return rs.getInt("isGuessed") == 1;
        }
    } catch (SQLException e) {
        e.printStackTrace();
    }
    return false;
}

/**
 * Check if a round is complete (either guessed or timed out)
 * A round is considered complete if:
 * - isGuessed=1 in the wordservice table OR
 * - There is a record for the next round in wordservice (indicating timer expired)
 */
public static boolean isRoundComplete(String sessionId, int roundNumber) {
    System.out.println("[GameServiceDAO] Checking if round " + roundNumber + " is complete for session " + sessionId);
    
    // First check if the round was guessed
    String sql = "SELECT ws.isGuessed FROM wordservice ws " +
                "JOIN gameservice gs ON ws.gameId = gs.gameId " +
                "WHERE gs.sessionId = ? AND ws.roundNumber = ?";
    try (Connection conn = DBConnect.getConnection();
         PreparedStatement stmt = conn.prepareStatement(sql)) {
        stmt.setString(1, sessionId);
        stmt.setInt(2, roundNumber);
        ResultSet rs = stmt.executeQuery();
        if (rs.next()) {
            boolean isGuessed = rs.getInt("isGuessed") == 1;
            if (isGuessed) {
                System.out.println("[GameServiceDAO] Round " + roundNumber + " is complete (word was guessed) for session " + sessionId);
                return true;
            }
        }
    } catch (SQLException e) {
        System.err.println("[GameServiceDAO] Error checking if round was guessed: " + e.getMessage());
    }
    
    // If not guessed, check if there's a next round already 
    // (which would indicate this round has ended due to timeout)
    sql = "SELECT COUNT(*) as nextRoundExists FROM wordservice ws " +
          "JOIN gameservice gs ON ws.gameId = gs.gameId " +
          "WHERE gs.sessionId = ? AND ws.roundNumber = ?";
    try (Connection conn = DBConnect.getConnection();
         PreparedStatement stmt = conn.prepareStatement(sql)) {
        stmt.setString(1, sessionId);
        stmt.setInt(2, roundNumber + 1);  // Check for next round
        ResultSet rs = stmt.executeQuery();
        if (rs.next() && rs.getInt("nextRoundExists") > 0) {
            System.out.println("[GameServiceDAO] Round " + roundNumber + " is complete (next round exists) for session " + sessionId);
            return true;
        }
    } catch (SQLException e) {
        System.err.println("[GameServiceDAO] Error checking if next round exists: " + e.getMessage());
    }
    
    System.out.println("[GameServiceDAO] Round " + roundNumber + " is NOT complete for session " + sessionId);
    return false;
}

/**
 * Increment the currentRound in the gameservice table
 * This should be called when a round ends (either by winning or timeout)
 */
public static synchronized void incrementGameRound(String sessionId) {
    // First check the current round to avoid race conditions
    int currentRound = getCurrentRoundNumber(sessionId);

    String sql = "UPDATE gameservice SET currentRound = ? WHERE sessionId = ?";
    try (Connection conn = DBConnect.getConnection();
         PreparedStatement stmt = conn.prepareStatement(sql)) {
        stmt.setInt(1, currentRound + 1);
        stmt.setString(2, sessionId);
        int updated = stmt.executeUpdate();
        if (updated > 0) {
            System.out.println("[GameServiceDAO] Incremented currentRound from " + currentRound + 
                             " to " + (currentRound + 1) + " for session: " + sessionId);
            // Ensure the word service row exists for the new round
            long gameId = getGameIdFromSessionId(sessionId);
            // Fetch the new current round after incrementing
            int newRound = getCurrentRoundNumber(sessionId);
            if (gameId != -1) {
                Server_Java.dbobj.WordServiceDAO.ensureRoundRowExists(gameId, newRound);
            }
        } else {
            System.err.println("[GameServiceDAO] Failed to increment currentRound for session: " + sessionId);
        }
    } catch (SQLException e) {
        System.err.println("[GameServiceDAO] Error incrementing currentRound: " + e.getMessage());
        e.printStackTrace();
    }
}

/**
 * Get the current round number from the gameservice table
 */
public static int getCurrentRoundNumber(String sessionId) {
    String sql = "SELECT currentRound FROM gameservice WHERE sessionId = ?";
    try (Connection conn = DBConnect.getConnection();
         PreparedStatement stmt = conn.prepareStatement(sql)) {
        stmt.setString(1, sessionId);
        ResultSet rs = stmt.executeQuery();
        if (rs.next()) {
            return rs.getInt("currentRound");
        }
    } catch (SQLException e) {
        System.err.println("[GameServiceDAO] Error getting currentRound: " + e.getMessage());
    }
    return 1; // Default to round 1 if not found
}

    /**
     * Mark a round as timed out (not guessed by anyone)
     */
    public static void markRoundTimedOut(String sessionId, int roundNumber) {
        String sql = "UPDATE wordservice ws " +
                     "JOIN gameservice gs ON ws.gameId = gs.gameId " +
                     "SET ws.isGuessed = 0, ws.guessedBy = NULL " +
                     "WHERE gs.sessionId = ? AND ws.roundNumber = ?";
        try (Connection conn = DBConnect.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, sessionId);
            stmt.setInt(2, roundNumber);
            stmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /**
     * Force round completion for all players in a game session
     * This ensures all players transition together when one player wins a round
     */
    public static void forceRoundCompletionForAllPlayers(String sessionId, int roundNumber) throws Exception {
        int currentRound = getCurrentRoundNumber(sessionId);
        
        // Mark the round as timed out (not guessed by anyone)
        markRoundTimedOut(sessionId, roundNumber);
        
        // Always increment the round to ensure all players transition together
        // The roundNumber parameter represents the round that just ended
        // We want to advance to the next round (roundNumber + 1)
        if (currentRound <= roundNumber) {
            incrementGameRound(sessionId);
            System.out.println("[GameServiceDAO] Forced round completion by incrementing currentRound for session " + sessionId + 
                             " from round " + roundNumber + " to " + (roundNumber + 1));
        } else {
            System.out.println("[GameServiceDAO] Round already advanced beyond " + roundNumber + 
                             " (current: " + currentRound + ") for session " + sessionId);
        }
    }

    // Returns the winner's username for a finished game session, or null if not finished or not set
    public static String getWinnerUsername(String sessionId) {
        String sql = "SELECT p.username FROM gameservice gs JOIN playeraccount p ON gs.winnerId = p.playerId WHERE gs.sessionId = ? AND gs.gameState = 'FINISHED'";
        try (Connection conn = DBConnect.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, sessionId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getString("username");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }
}