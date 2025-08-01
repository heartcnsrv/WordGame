package Server_Java.implementations;

import Server_Java.dbobj.LoginServiceDAO;
import service.*;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class LoginServiceImpl extends LoginServicePOA {

    private final Map<String, String> userToSession = new ConcurrentHashMap<>();
    private final Map<String, String> sessionToUser = new ConcurrentHashMap<>();

    @Override
    public LoginResult loginPlayer(String username, String password)
            throws InvalidCredentials, AlreadyLoggedIn {
        // First validate credentials
        LoginServiceDAO.validateCredentials(username, password, "players");

        // Check if user is already in memory session
        if (userToSession.containsKey(username)) {
            // If they are, check if their session is still valid
            String sessionId = userToSession.get(username);
            if (sessionToUser.containsKey(sessionId)) {
                // Check if the session is still valid by checking the database
                try {
                    if (LoginServiceDAO.isUserLoggedIn(username)) {
                        throw new AlreadyLoggedIn("Player is already logged in.");
                    } else {
                        // Session is invalid, clean it up
                        userToSession.remove(username);
                        sessionToUser.remove(sessionId);
                    }
                } catch (Exception e) {
                    // If we can't check the database, assume session is invalid
                    userToSession.remove(username);
                    sessionToUser.remove(sessionId);
                }
            } else {
                // Session is invalid, clean it up
                userToSession.remove(username);
            }
        }

        // Create new session
        String sessionId = createSession(username);
        return new LoginResult(true, false, sessionId);
    }

    @Override
    public LoginResult loginAdmin(String username, String password)
            throws InvalidCredentials, AlreadyLoggedIn {
        // First validate credentials
        LoginServiceDAO.validateCredentials(username, password, "admins");

        // Check if user is already in memory session
        if (userToSession.containsKey(username)) {
            // If they are, check if their session is still valid
            String sessionId = userToSession.get(username);
            if (sessionToUser.containsKey(sessionId)) {
                // Check if the session is still valid by checking the database
                try {
                    if (LoginServiceDAO.isUserLoggedIn(username)) {
                        throw new AlreadyLoggedIn("Admin is already logged in.");
                    } else {
                        // Session is invalid, clean it up
                        userToSession.remove(username);
                        sessionToUser.remove(sessionId);
                    }
                } catch (Exception e) {
                    // If we can't check the database, assume session is invalid
                    userToSession.remove(username);
                    sessionToUser.remove(sessionId);
                }
            } else {
                // Session is invalid, clean it up
                userToSession.remove(username);
            }
        }

        // Create new session
        String sessionId = createSession(username);
        return new LoginResult(true, false, sessionId);
    }

    @Override
    public LoginResult forceLoginPlayer(String username, String password, String table)
            throws InvalidCredentials {
        LoginServiceDAO.validateCredentials(username, password, table);

        boolean forced = false;
        if (userToSession.containsKey(username)) {
            String oldSession = userToSession.remove(username);
            sessionToUser.remove(oldSession);
            forced = true;
        }

        String sessionId = createSession(username);
        return new LoginResult(true, forced, sessionId);
    }

    @Override
    public boolean logoutPlayer(String sessionId) {
        String username = sessionToUser.remove(sessionId);
        if (username != null) {
            userToSession.remove(username);

            // Update isLoggedIn flag in database
            try {
                LoginServiceDAO.updateLoginStatus(username, false);
            } catch (Exception e) {
                System.err.println("Failed to update logout status for " + username + ": " + e.getMessage());
            }
            return true;
        }
        return false;
    }

    private String createSession(String username) {
        String sessionId = UUID.randomUUID().toString();
        userToSession.put(username, sessionId);
        sessionToUser.put(sessionId, username);

        // Update isLoggedIn flag in database
        try {
            LoginServiceDAO.updateLoginStatus(username, true);
        } catch (Exception e) {
            System.err.println("Failed to update login status for " + username + ": " + e.getMessage());
        }

        return sessionId;
    }
}
