package Server_Java.dbobj;

import Server_Java.dbconnection.DBConnect;
import service.GameSession;
import service.NoOpponentFound;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.Random;
import Server_Java.dbobj.GameServiceDAO;
import Server_Java.dbobj.AdminServiceDAO;

public class GameManagerDAO {
    public static String createGameSession(String username) {
        String gameId = UUID.randomUUID().toString();
        
        // First, check if the player already has an active session
        String checkQuery = "SELECT gs.sessionId, gs.gameState FROM gameservice gs " +
                           "JOIN gameservice_players gsp ON gs.sessionId = gsp.sessionId " +
                           "JOIN playeraccount p ON gsp.playerId = p.playerId " +
                           "WHERE p.username = ? AND gs.gameState IN ('WAITING', 'PLAYING')";
        
        // Insert new game session
        String insertSessionQuery = "INSERT INTO gameservice (sessionId, gameState, currentRound, startTime) " +
                           "VALUES (?, 'WAITING', 1, CURRENT_TIMESTAMP)";
        
        String insertPlayerQuery = "INSERT INTO gameservice_players (sessionId, playerId) VALUES (?, (SELECT playerId FROM playeraccount WHERE username = ?))";
        
        try (Connection conn = DBConnect.getConnection();
             PreparedStatement checkStmt = conn.prepareStatement(checkQuery);
             PreparedStatement insertSessionStmt = conn.prepareStatement(insertSessionQuery);
             PreparedStatement insertPlayerStmt = conn.prepareStatement(insertPlayerQuery)) {
            
            // Check if player is already in an active session
            checkStmt.setString(1, username);
            ResultSet rs = checkStmt.executeQuery();
            
            if (rs.next()) {
                String existingSessionId = rs.getString("sessionId");
                String gameState = rs.getString("gameState");
                
                System.out.println("Player " + username + " already has a session: " + existingSessionId + 
                                  " (State: " + gameState + ")");
                
                // If session is still valid, return it
                return existingSessionId;
            }
            
            // Create a new session
            insertSessionStmt.setString(1, gameId);
            insertSessionStmt.executeUpdate();
            
            // Add the host to gameservice_players
            insertPlayerStmt.setString(1, gameId);
            insertPlayerStmt.setString(2, username);
            insertPlayerStmt.executeUpdate();
            
            System.out.println("Created new game session: " + gameId + " for player: " + username);
            return gameId;
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }
    
    public static String joinGameSession(String username, String gameId) throws NoOpponentFound {
        System.out.println("[GameManagerDAO] Player " + username + " attempting to join session " + gameId);
        
        // First, check if the player is already part of this session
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
                // Player is already in this session, just return the gameId
                System.out.println("[GameManagerDAO] Player " + username + " is already in session " + gameId);
                return gameId;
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
            
            System.out.println("[GameManagerDAO] Player " + username + " joined session " + gameId);
            return gameId;
        } catch (SQLException e) {
            System.err.println("[GameManagerDAO] SQL error joining game session: " + e.getMessage());
            e.printStackTrace();
            throw new NoOpponentFound("Error joining game: " + e.getMessage());
        }
    }
    
    public static String findAndJoinWaitingSession(String username) throws NoOpponentFound {
        // Add debug message at the start
        System.out.println("[GameManagerDAO] Player " + username + " looking for a waiting session");

        String findQuery = "SELECT gs.sessionId FROM gameservice gs WHERE gs.gameState = 'WAITING' ORDER BY gs.startTime ASC";
        
        try (Connection conn = DBConnect.getConnection();
             PreparedStatement findStmt = conn.prepareStatement(findQuery)) {
            
            ResultSet rs = findStmt.executeQuery();
            
            while (rs.next()) {
                String gameId = rs.getString("sessionId");
                
                // Check player count
                String countPlayersQuery = "SELECT COUNT(*) as player_count FROM gameservice_players WHERE sessionId = ?";
                try (PreparedStatement countPlayersStmt = conn.prepareStatement(countPlayersQuery)) {
                    countPlayersStmt.setString(1, gameId);
                    ResultSet countRs = countPlayersStmt.executeQuery();
                    int playerCount = 0;
                    if (countRs.next()) {
                        playerCount = countRs.getInt("player_count");
                    }
                    if (playerCount < 5) {
                        // Try to join this session
                        try {
                            return joinGameSession(username, gameId);
                        } catch (NoOpponentFound e) {
                            // Try next session
                            continue;
                        }
                    }
                }
            }
            // No suitable session found, return null
            return null;
        } catch (SQLException e) {
            System.err.println("[GameManagerDAO] SQL error finding waiting session: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }
    
    public static GameSession[] listActiveGameSessions() {
        String query = "SELECT gs.sessionId, gs.gameState, gs.startTime, gsp.playerId, p.username FROM gameservice gs " +
                      "JOIN gameservice_players gsp ON gs.sessionId = gsp.sessionId " +
                      "JOIN playeraccount p ON gsp.playerId = p.playerId " +
                      "WHERE gs.gameState IN ('WAITING', 'PLAYING')";
        
        List<GameSession> sessions = new ArrayList<>();
        
        try (Connection conn = DBConnect.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            ResultSet rs = stmt.executeQuery();
            
            // Map sessionId to GameSession
            java.util.Map<String, GameSession> sessionMap = new java.util.HashMap<>();
            while (rs.next()) {
                String sessionId = rs.getString("sessionId");
                GameSession session = sessionMap.get(sessionId);
                if (session == null) {
                    session = new GameSession();
                    session.gameId = sessionId;
                    session.startTime = rs.getTimestamp("startTime").toString();
                    session.sessionStatus = rs.getString("gameState");
                    session.playerUsernames = new String[0];
                    sessionMap.put(sessionId, session);
                }
                // Add player to session
                String username = rs.getString("username");
                java.util.List<String> playerList = new java.util.ArrayList<>();
                if (session.playerUsernames != null) {
                    java.util.Collections.addAll(playerList, session.playerUsernames);
                }
                playerList.add(username);
                session.playerUsernames = playerList.toArray(new String[0]);
            }
            
            sessions.addAll(sessionMap.values());
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return sessions.toArray(new GameSession[0]);
    }
    
    public static void cleanupOrphanedSessions() {
        System.out.println("[GameManagerDAO] Starting cleanup of orphaned sessions");
        // First, log waiting sessions before cleanup
        try (Connection conn = DBConnect.getConnection();
             PreparedStatement logStmt = conn.prepareStatement(
                 "SELECT sessionId, gameState, TIMESTAMPDIFF(SECOND, startTime, CURRENT_TIMESTAMP) as age_seconds " +
                 "FROM gameservice WHERE gameState IN ('WAITING', 'PLAYING')")) {
            ResultSet rs = logStmt.executeQuery();
            System.out.println("[GameManagerDAO] Current active sessions before cleanup:");
            while (rs.next()) {
                System.out.println("[GameManagerDAO] Session " + rs.getString("sessionId") + 
                                 " state: " + rs.getString("gameState") +
                                 " age: " + rs.getInt("age_seconds") + " seconds");
            }
        }
        catch (SQLException e) {
            e.printStackTrace();
        }
        
        // Get the admin-configured wait time instead of using hard-coded 60 seconds
        short waitTimeInSeconds = AdminServiceDAO.getWaitTime();
        if (waitTimeInSeconds <= 0) {
            waitTimeInSeconds = 10; // Default to 10 seconds
        }
        
        // Use the configured wait time for checking expired sessions
        String selectExpiredWaiting = "SELECT sessionId FROM gameservice WHERE gameState = 'WAITING' AND TIMESTAMPDIFF(SECOND, startTime, CURRENT_TIMESTAMP) > ?";
        try (Connection conn = DBConnect.getConnection();
             PreparedStatement selectStmt = conn.prepareStatement(selectExpiredWaiting)) {
            selectStmt.setShort(1, waitTimeInSeconds);
            ResultSet rs = selectStmt.executeQuery();
            while (rs.next()) {
                String sessionId = rs.getString("sessionId");
                // Try to set to PLAYING if ready
                setSessionToPlayingIfReady(sessionId);
            }
        } catch (SQLException e) {
            System.err.println("[GameManagerDAO] Error checking expired WAITING sessions: " + e.getMessage());
        }
        
        // Use the configured wait time for ending stale sessions
        String waitingQuery = "UPDATE gameservice SET gameState = 'ENDED' " +
                            "WHERE gameState = 'WAITING' AND " +
                            "TIMESTAMPDIFF(SECOND, startTime, CURRENT_TIMESTAMP) > ?";
        try (Connection conn = DBConnect.getConnection();
             PreparedStatement stmt = conn.prepareStatement(waitingQuery)) {
            stmt.setShort(1, waitTimeInSeconds);
            int updated = stmt.executeUpdate();
            if (updated > 0) {
                System.out.println("[GameManagerDAO] Ended " + updated + " stale WAITING sessions (timeout: " + waitTimeInSeconds + "s)");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        // End PLAYING sessions with only one player
        String onePlayerQuery = "UPDATE gameservice gs SET gs.gameState = 'ENDED' " +
                              "WHERE gs.gameState = 'PLAYING' AND " +
                              "(SELECT COUNT(*) FROM gameservice_players gsp WHERE gsp.sessionId = gs.sessionId) = 1";
        try (Connection conn = DBConnect.getConnection();
             PreparedStatement stmt = conn.prepareStatement(onePlayerQuery)) {
            int updated = stmt.executeUpdate();
            if (updated > 0) {
                System.out.println("[GameManagerDAO] Ended " + updated + " PLAYING sessions with only one player");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        // End sessions where all players are offline
        String offlinePlayerQuery = "UPDATE gameservice gs SET gs.gameState = 'ENDED' " +
                                  "WHERE gs.gameState IN ('WAITING', 'PLAYING') AND NOT EXISTS (" +
                                  "SELECT 1 FROM gameservice_players gsp " +
                                  "JOIN playeraccount p ON gsp.playerId = p.playerId " +
                                  "WHERE gsp.sessionId = gs.sessionId AND p.isLoggedIn = 1)";
        try (Connection conn = DBConnect.getConnection();
             PreparedStatement stmt = conn.prepareStatement(offlinePlayerQuery)) {
            int updated = stmt.executeUpdate();
            if (updated > 0) {
                System.out.println("[GameManagerDAO] Ended " + updated + " sessions with all players offline");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        // After cleanup, log session states again
        try (Connection conn = DBConnect.getConnection();
             PreparedStatement logStmt = conn.prepareStatement(
                 "SELECT sessionId, gameState FROM gameservice")) {
            ResultSet rs = logStmt.executeQuery();
            System.out.println("[GameManagerDAO] Session states after cleanup:");
            while (rs.next()) {
                System.out.println("[GameManagerDAO] Session " + rs.getString("sessionId") + 
                                 " state: " + rs.getString("gameState"));
            }
        }
        catch (SQLException e) {
            e.printStackTrace();
        }
    }
    
    /**
     * Set the session to PLAYING if there are at least 2 players and the session is still WAITING
     */
    public static void setSessionToPlayingIfReady(String sessionId) {
        String countPlayersQuery = "SELECT COUNT(*) as player_count FROM gameservice_players WHERE sessionId = ?";
        String checkStateQuery = "SELECT gameState FROM gameservice WHERE sessionId = ?";
        String updateStatusQuery = "UPDATE gameservice SET gameState = 'PLAYING' WHERE sessionId = ?";
        try (Connection conn = DBConnect.getConnection();
             PreparedStatement countPlayersStmt = conn.prepareStatement(countPlayersQuery);
             PreparedStatement checkStateStmt = conn.prepareStatement(checkStateQuery);
             PreparedStatement updateStatusStmt = conn.prepareStatement(updateStatusQuery)) {
            // Count players
            countPlayersStmt.setString(1, sessionId);
            ResultSet countRs = countPlayersStmt.executeQuery();
            int playerCount = 0;
            if (countRs.next()) {
                playerCount = countRs.getInt("player_count");
            }
            // Check current state
            checkStateStmt.setString(1, sessionId);
            ResultSet stateRs = checkStateStmt.executeQuery();
            String state = null;
            if (stateRs.next()) {
                state = stateRs.getString("gameState");
            }
            // If there are at least 2 players and still WAITING, set to PLAYING
            if (playerCount >= 2 && "WAITING".equals(state)) {
                updateStatusStmt.setString(1, sessionId);
                updateStatusStmt.executeUpdate();
                System.out.println("[GameManagerDAO] Session " + sessionId + " set to PLAYING (" + playerCount + " players)");
            }
        } catch (SQLException e) {
            System.err.println("[GameManagerDAO] Error setting session to PLAYING: " + e.getMessage());
        }
    }
}