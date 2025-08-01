package Server_Java.implementations;

import service.GameManagerServicePOA;
import service.GameSession;
import service.NoOpponentFound;
import Server_Java.dbobj.GameManagerDAO;
import java.util.UUID;

public class GameManagerServiceImpl extends GameManagerServicePOA {
    
    @Override
    public String joinOrCreateGameSession(String username) {
        System.out.println("[GameManagerServiceImpl] Player " + username + " requesting to join or create a game session");
        
        if (username == null || username.trim().isEmpty()) {
            System.err.println("[GameManagerServiceImpl] Received null or empty username");
            return null;
        }
        
        try {
            // Always clean up orphaned sessions first
            GameManagerDAO.cleanupOrphanedSessions();
            
            // Try to find and join an existing waiting game session
            System.out.println("[GameManagerServiceImpl] Looking for existing sessions for " + username);
            String gameId = GameManagerDAO.findAndJoinWaitingSession(username);
            
            // If we joined an existing game, return the game ID
            if (gameId != null) {
                System.out.println("[GameManagerServiceImpl] Player " + username + " joined existing session: " + gameId);
                return gameId;
            }
            
            // If no waiting session found or couldn't join any, create a new one
            System.out.println("[GameManagerServiceImpl] No suitable waiting sessions found, creating new session for " + username);
            gameId = GameManagerDAO.createGameSession(username);
            if (gameId != null) {
                System.out.println("[GameManagerServiceImpl] Player " + username + " created new session: " + gameId);
            } else {
                System.err.println("[GameManagerServiceImpl] Failed to create a session for player: " + username);
            }
            return gameId;
            
        } catch (Exception e) {
            System.err.println("[GameManagerServiceImpl] Error in joinOrCreateGameSession for " + username + ": " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }
    
    @Override
    public GameSession[] listActiveGameSessions() {
        try {
            // Always clean up orphaned sessions before listing active ones
            GameManagerDAO.cleanupOrphanedSessions();
            
            GameSession[] sessions = GameManagerDAO.listActiveGameSessions();
            System.out.println("[GameManagerServiceImpl] Found " + (sessions != null ? sessions.length : 0) + " active sessions");
            
            // Log details of each session
            if (sessions != null) {
                for (GameSession session : sessions) {
                    StringBuilder players = new StringBuilder();
                    if (session.playerUsernames != null) {
                        for (String player : session.playerUsernames) {
                            if (players.length() > 0) players.append(", ");
                            players.append(player);
                        }
                    }
                    System.out.println("[GameManagerServiceImpl] Session: " + session.gameId + 
                                      ", Status: " + session.sessionStatus + 
                                      ", Players: " + players.toString());
                }
            }
            
            return sessions;
        } catch (Exception e) {
            System.err.println("[GameManagerServiceImpl] Error listing active sessions: " + e.getMessage());
            e.printStackTrace();
            return new GameSession[0]; // Return empty array instead of null
        }
    }
}
