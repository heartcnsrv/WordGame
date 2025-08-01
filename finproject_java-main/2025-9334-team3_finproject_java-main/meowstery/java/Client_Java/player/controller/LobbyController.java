package Client_Java.player.controller;

import Client_Java.player.model.LobbyModel;
import Client_Java.player.view.LobbyView;
import Server_Java.CORBA.PlayerCORBA;
import Server_Java.CORBA.AdminCORBA;
import service.GameManagerService;
import service.GameSession;

import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.net.InetAddress;

/**
 * LobbyController - Handles the logic for the lobby screen where players wait
 * for a game session
 */
public class LobbyController {
    private LobbyView view;
    private LobbyModel model;
    private Timer pollingTimer;
    private int connectionAttempts = 0;
    private static final int MAX_CONNECTION_ATTEMPTS = 5;
    private static final int POLLING_INTERVAL = 1000; // 1 second polling
    // This will be overriden by admin's configured value
    private int matchmakingTimeout = 10000; // Default 10 seconds timeout
    private boolean isTransitioningToGame = false;
    private Timer countdownTimer;
    private int countdownSeconds = 10;
    private boolean isCountdownActive = false;
    private long matchmakingStartTime;
    private String[] orbArgs = null;

    /**
     * Constructor initializes the model and view
     */
    public LobbyController(String username) {
        this.model = new LobbyModel(username);
        this.view = new LobbyView();
        System.out.println("[LobbyController] Initialized for user: " + username);

        // Get the current ORB args from PlayerCORBA for complete reinitialization
        try {
            this.orbArgs = getOrbArgs();
        } catch (Exception e) {
            System.err.println("[LobbyController] Failed to get ORB args: " + e.getMessage());
        }
    }

    /**
     * Method to get ORB args from existing connection
     */
    private String[] getOrbArgs() {
        try {
            // Try to extract host and port info from server details if possible
            // This is a fallback approach since we can't directly access ORB properties
            String host = "localhost";
            String port = "1050";

            try {
                // Get the current game manager service - we'll extract connection info from it if possible
                GameManagerService gameManagerService = PlayerCORBA.getInstance().getGameManagerService();
                if (gameManagerService != null) {
                    // The connection is working, so we'll just use the existing saved args from PlayerCORBA
                    System.out.println("[LobbyController] Using existing CORBA connection parameters");
                }
            } catch (Exception e) {
                System.err.println("[LobbyController] Error checking GameManagerService: " + e.getMessage());
            }

            return new String[] {
                    "-ORBInitialHost", host,
                    "-ORBInitialPort", port
            };
        } catch (Exception e) {
            System.err.println("[LobbyController] Error extracting ORB args: " + e.getMessage());

            // Fallback to default values if extraction fails
            return new String[] {
                    "-ORBInitialHost", "localhost",
                    "-ORBInitialPort", "1050"
            };
        }
    }

    /**
     * Complete CORBA reinitialization method
     */
    private void completeCorbaReset() {
        try {
            System.out.println("[LobbyController] Performing complete CORBA reset");

            // First make sure all resources are released
            PlayerCORBA.getInstance().shutdown();

            // Then wait a moment to ensure proper shutdown
            try {
                Thread.sleep(100);
            } catch (InterruptedException ie) {
                // Ignore
            }

            // Now reinitialize with clean state
            PlayerCORBA.getInstance().reinitialize();
            System.out.println("[LobbyController] CORBA reset completed successfully");
        } catch (Exception e) {
            System.err.println("[LobbyController] CORBA reset failed: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Show the lobby view
     */
    public void showLobbyView() {
        SwingUtilities.invokeLater(() -> {
            // First, get the timeout before showing view for immediate timer display
            try {
                fetchMatchmakingTimeout();
            } catch (Exception e) {
                System.out.println("[LobbyController] Error fetching timeout, using default: " + e.getMessage());
                matchmakingTimeout = 30000; // 30 seconds
            }

            // Set view visible first
            view.setVisible(true);

            // Show timer immediately with full time
            int fullSeconds = matchmakingTimeout / 1000;
            view.updateWaitingMessage("Starting matchmaking...");
            view.showMatchmakingTimer(fullSeconds);

            // Start matchmaking immediately with the UI already showing timer
            startWaiting();
        });
    }

    /**
     * Start waiting for a game session
     * This will either join an existing session or create a new one
     */
    public void startWaiting() {
        if (model.isWaiting()) {
            return; // Already waiting
        }

        // Reset game session ID explicitly to avoid stale references
        model.setGameSessionId(null);
        connectionAttempts = 0;
        model.setWaiting(true);
        isTransitioningToGame = false;
        isCountdownActive = false;

        // Make sure any UI elements from previous attempts are removed
        SwingUtilities.invokeLater(() -> {
            view.removeRestartButton();
            view.removeMainMenuButton();
        });

        // Record the exact start time for accurate timing
        matchmakingStartTime = System.currentTimeMillis();

        try {
            // Update UI immediately
            SwingUtilities.invokeLater(() -> {
                view.updateWaitingMessage("Finding opponent...");
                view.showMatchmakingTimer(matchmakingTimeout / 1000);
            });

            // Full CORBA reset before matchmaking to ensure clean state
            completeCorbaReset();

            // Try to get the GameManagerService
            GameManagerService gameManagerService = PlayerCORBA.getInstance().getGameManagerService();

            if (gameManagerService == null) {
                throw new Exception("Could not connect to game server - service unavailable");
            }

            // Update the view to show connecting status
            SwingUtilities.invokeLater(() -> {
                view.updateWaitingMessage("Connecting to game server...");
                view.updateStatus("CONNECTING");
                view.updatePlayersList(new String[] { model.getUsername() });
            });

            // First check if we need to clean up any old sessions from this player
            try {
                // Get all active sessions
                GameSession[] sessions = gameManagerService.listActiveGameSessions();

                // Look for any sessions with this player and in PLAYING state
                // These could be stale sessions that need cleanup
                for (GameSession session : sessions) {
                    for (String playerName : session.playerUsernames) {
                        if (playerName.equals(model.getUsername()) && "PLAYING".equals(session.sessionStatus)) {
                            System.out.println("[LobbyController] Found stale PLAYING session for this player: " +
                                    session.gameId + " - ignoring this session for new matchmaking");

                            // We don't have a direct way to leave sessions via the interface,
                            // but we can avoid problems by ensuring we don't reuse this session ID
                            if (session.gameId.equals(model.getGameSessionId())) {
                                model.setGameSessionId(null);
                                System.out.println("[LobbyController] Reset stale game session ID");
                            }

                            // Only need to handle one session
                            break;
                        }
                    }
                }
            } catch (Exception ex) {
                // Log but continue - this is just a cleanup attempt
                System.err.println("[LobbyController] Error during stale session cleanup: " + ex.getMessage());
            }

            // Join or create a game session
            System.out.println("[LobbyController] Player " + model.getUsername() + " calling joinOrCreateGameSession");
            String gameSessionId = null;

            // Try joining with retry on failure
            try {
                // CRITICAL FIX: Use a completely different approach to username handling
                // Create a stable, simple username that avoids CORBA serialization issues
                String stableUsername;

                // Get original username first
                String originalUsername = model.getUsername();

                // If the username is valid, use it as a base but ensure it's CORBA-safe
                if (originalUsername != null && !originalUsername.trim().isEmpty()) {
                    // Remove any special characters that might cause CORBA issues
                    stableUsername = originalUsername.trim().replaceAll("[^a-zA-Z0-9]", "");

                    // If that removed everything, use a fallback
                    if (stableUsername.isEmpty()) {
                        stableUsername = "player" + Math.abs((int)(System.currentTimeMillis() % 1000));
                    }
                } else {
                    // Create a simple fallback username
                    stableUsername = "player" + Math.abs((int)(System.currentTimeMillis() % 1000));
                }

                // Only use ASCII characters to ensure CORBA compatibility
                stableUsername = stableUsername.substring(0, Math.min(stableUsername.length(), 20));

                // Update the model with our sanitized username
                model.setUsername(stableUsername);

                // DEBUGGING: Print exact username details
                System.out.println("[LobbyController] Using CORBA-safe username: '" + stableUsername +
                        "', Length: " + stableUsername.length());

                // Pause briefly to ensure CORBA connection stability
                try {
                    Thread.sleep(100);
                } catch (InterruptedException ie) {
                    // Ignore
                }

                // Call the service with our carefully prepared username
                gameManagerService = PlayerCORBA.getInstance().getGameManagerService();
                gameSessionId = gameManagerService.joinOrCreateGameSession(stableUsername);

                if (gameSessionId == null || gameSessionId.isEmpty()) {
                    // Quick retry with fresh connection
                    System.out.println("[LobbyController] First attempt returned null/empty ID, retrying...");
                    completeCorbaReset();

                    // Wait after reset
                    try {
                        Thread.sleep(200);
                    } catch (InterruptedException ie) {
                        // Ignore
                    }

                    gameManagerService = PlayerCORBA.getInstance().getGameManagerService();

                    // Try with an even simpler username on retry
                    String retryUsername = "player" + Math.abs((int)(System.currentTimeMillis() % 1000));
                    System.out.println("[LobbyController] Retry with simplified username: '" + retryUsername + "'");

                    gameSessionId = gameManagerService.joinOrCreateGameSession(retryUsername);

                    // Update model if successful
                    if (gameSessionId != null && !gameSessionId.isEmpty()) {
                        model.setUsername(retryUsername);
                    }
                }
            } catch (Exception e) {
                System.err.println("[LobbyController] Join attempt failed: " + e.getMessage());

                // Try once more with the most basic approach possible
                try {
                    completeCorbaReset();

                    // Wait after reset
                    try {
                        Thread.sleep(300);
                    } catch (InterruptedException ie) {
                        // Ignore
                    }

                    gameManagerService = PlayerCORBA.getInstance().getGameManagerService();

                    // Create the simplest possible username - just "player" + random number
                    final String emergencyUsername = "player" + Math.abs((int)(System.currentTimeMillis() % 1000));

                    System.out.println("[LobbyController] EMERGENCY username attempt: '" + emergencyUsername + "'");

                    // Update model immediately
                    model.setUsername(emergencyUsername);

                    // Make the call with our emergency username
                    gameSessionId = gameManagerService.joinOrCreateGameSession(emergencyUsername);
                } catch (Exception e2) {
                    throw new Exception("Failed to join or create session after multiple attempts: " + e2.getMessage());
                }
            }

            if (gameSessionId == null || gameSessionId.isEmpty()) {
                throw new Exception("Failed to create or join a game session - received empty session ID");
            }

            // Debug: Log the session ID
            System.out.println("[LobbyController] Player " + model.getUsername() +
                    " connected to session: " + gameSessionId);

            model.setGameSessionId(gameSessionId);

            // --- NEW CODE: Adjust matchmaking timer based on session start time ---
            try {
                GameSession session = null;
                GameSession[] sessions = gameManagerService.listActiveGameSessions();
                for (GameSession s : sessions) {
                    if (s.gameId.equals(gameSessionId)) {
                        session = s;
                        break;
                    }
                }
                if (session == null) {
                    throw new Exception("Game session not found for ID: " + gameSessionId);
                }
                String startTimeStr = session.startTime;
                java.time.LocalDateTime startTime = java.time.LocalDateTime.parse(startTimeStr.replace(".0", ""), java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                java.time.LocalDateTime now = java.time.LocalDateTime.now();
                long elapsed = java.time.Duration.between(startTime, now).getSeconds();
                int remaining = matchmakingTimeout / 1000 - (int) elapsed;
                if (remaining < 0) remaining = 0;
                // Only update timer if remaining is less than the default
                if (remaining < matchmakingTimeout / 1000) {
                    view.showMatchmakingTimer(remaining);
                }

            } catch (Exception ex) {
                System.err.println("[LobbyController] Error adjusting matchmaking timer: " + ex.getMessage());
            }

            // Check if the session is already in PLAYING state
            boolean isPlaying = checkIfSessionIsPlaying(gameSessionId);

            if (isPlaying) {
                // If already in playing state, go directly to game screen
                System.out.println("[LobbyController] Session " + gameSessionId +
                        " is already PLAYING. Navigating to game immediately.");
                view.updateWaitingMessage("Game already in progress!");
                view.updateStatus("PLAYING");
                stopCountdown();
                navigateToGameScreen();
                return;
            }

            // Update the view to show waiting status
            view.updateWaitingMessage("Connected! Waiting for opponent...");
            view.updateStatus("WAITING");
            view.updatePlayersList(new String[] { model.getUsername() });

            // Start the countdown
            startCountdown();

            // Start polling for game session status
            startPolling();
        } catch (Exception e) {
            handleMatchmakingError(e);
        }
    }

    /**
     * Check if a session is already in PLAYING state
     */
    private boolean checkIfSessionIsPlaying(String gameSessionId) {
        try {
            // Check if this is a rematchmaking attempt (a retry after finding no opponent)
            boolean isRematchAttempt = (System.currentTimeMillis() - matchmakingStartTime < 2000);

            GameManagerService gameManagerService = PlayerCORBA.getInstance().getGameManagerService();
            GameSession[] sessions = gameManagerService.listActiveGameSessions();

            System.out.println("[LobbyController] Active sessions:");
            for (GameSession session : sessions) {
                System.out.println("  - Session " + session.gameId +
                        " Status: " + session.sessionStatus +
                        " Players: " + String.join(", ", session.playerUsernames));

                if (session.gameId.equals(gameSessionId)) {
                    // Update the view with players in this session
                    view.updatePlayersList(session.playerUsernames);

                    // If this is a rematch attempt, we don't want to auto-join a PLAYING session
                    // This prevents the auto-redirect to game when rematchmaking
                    if ("PLAYING".equals(session.sessionStatus)) {
                        if (isRematchAttempt) {
                            System.out.println("[LobbyController] Found PLAYING session during rematch attempt - " +
                                    "ignoring to start fresh matchmaking");

                            // Handle this as if it's a new matchmaking attempt
                            return false;
                        }
                        return true;
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("[LobbyController] Error checking if session is playing: " + e.getMessage());
        }
        return false;
    }

    /**
     * Stop waiting for a game session
     */
    public void stopWaiting() {
        // Set model state first
        model.setWaiting(false);

        // Stop all active timers
        if (pollingTimer != null) {
            pollingTimer.stop();
            pollingTimer = null;
        }

        if (countdownTimer != null) {
            countdownTimer.stop();
            countdownTimer = null;
        }

        // Reset all state flags
        connectionAttempts = 0;
        isTransitioningToGame = false;
        isCountdownActive = false;

        // Make sure the UI is properly reset
        SwingUtilities.invokeLater(() -> {
            try {
                // Hide all timers
                view.hideCountdown();
                view.hideMatchmakingTimer();
            } catch (Exception e) {
                // Just log any UI errors, don't rethrow
                System.err.println("[LobbyController] Error resetting UI in stopWaiting: " + e.getMessage());
            }
        });

        // Wait a brief moment to ensure timers have actually stopped
        try {
            Thread.sleep(50);
        } catch (InterruptedException e) {
            // Ignore
        }

        // IMPORTANT: Do not reset game session ID if we're transitioning to game
        if (!isTransitioningToGame) {
            // Make sure we reset game session ID
            System.out.println("[LobbyController] Resetting game session ID in stopWaiting()");
            model.setGameSessionId(null);
        } else {
            System.out.println("[LobbyController] Preserving game session ID during transition: " + model.getGameSessionId());
        }

        System.out.println("[LobbyController] Matchmaking stopped and all resources released");
    }

    /**
     * Start polling for game session status
     */
    private void startPolling() {
        if (pollingTimer != null) {
            pollingTimer.stop();
        }
        pollingTimer = new Timer(500, e -> {
            if (!model.isWaiting() || model.getGameSessionId() == null) {
                pollingTimer.stop();
                return;
            }
            try {
                fetchMatchmakingTimeout();
                long elapsedTime = System.currentTimeMillis() - matchmakingStartTime;
                updateCountdownMessage();
                GameManagerService gameManagerService = PlayerCORBA.getInstance().getGameManagerService();
                if (gameManagerService == null) {
                    completeCorbaReset();
                    gameManagerService = PlayerCORBA.getInstance().getGameManagerService();
                    if (gameManagerService == null) {
                        throw new Exception("Lost connection to game server");
                    }
                }
                GameSession[] sessions = gameManagerService.listActiveGameSessions();
                boolean foundSession = false;
                for (GameSession session : sessions) {
                    if (session.gameId.equals(model.getGameSessionId())) {
                        foundSession = true;
                        view.updatePlayersList(session.playerUsernames);
                        boolean playerInSession = false;
                        for (String player : session.playerUsernames) {
                            if (player.equals(model.getUsername())) {
                                playerInSession = true;
                                break;
                            }
                        }
                        if (!playerInSession) {
                            stopPolling();
                            stopCountdown();
                            view.updateWaitingMessage("Lobby full. Joining a new lobby...");
                            restartSession();
                            return;
                        }
                        // Only start game if session status is PLAYING and at least 2 players
                        if ("PLAYING".equals(session.sessionStatus) && session.playerUsernames.length >= 2) {
                            stopPolling();
                            stopCountdown();
                            navigateToGameScreen();
                            return;
                        }
                        // If matchmaking timeout reached
                        if (elapsedTime >= matchmakingTimeout) {
                            if (session.playerUsernames.length <= 1) {
                                stopPolling();
                                stopCountdown();
                                if (model.isWaiting()) {
                                    model.setWaiting(false);
                                    String errorMessage = "No opponent found within " + (matchmakingTimeout/1000) + " seconds. Please try again.";
                                    view.showError(errorMessage);
                                    view.updateWaitingMessage("No meow found");
                                    view.updateStatus("TIMEOUT");
                                    model.setGameSessionId(null);
                                    view.addRestartButton(evt -> {
                                        view.removeRestartButton();
                                        view.removeMainMenuButton();
                                        stopWaiting();
                                        completeCorbaReset();
                                        startWaiting();
                                    });
                                    view.addMainMenuButton(evt -> {
                                        stopWaiting();
                                        completeCorbaReset();
                                        view.dispose();
                                        SwingUtilities.invokeLater(() -> {
                                            new UserMainController(model.getUsername()).showMainView();
                                        });
                                    });
                                }
                                return;
                            } else {
                                // There are 2+ players, so keep polling and waiting for PLAYING state
                                view.updateWaitingMessage("Enough players! Waiting for game to start...");
                                view.updateStatus("LOADING GAME");
                                // Do not stop polling
                            }
                        } else {
                            // Otherwise, just keep updating the player list and waiting message
                            if (session.playerUsernames.length >= 2) {
                                view.updateWaitingMessage("Ready! Waiting for host to start the game...");
                                view.updateStatus("LOADING");
                            } else {
                                view.updateWaitingMessage("Waiting for more players to join...");
                            }
                        }
                        break;
                    }
                }
                if (!foundSession) {
                    connectionAttempts++;
                    if (connectionAttempts >= MAX_CONNECTION_ATTEMPTS) {
                        stopPolling();
                        stopCountdown();
                        view.updateWaitingMessage("Game session lost. Reconnecting...");
                        restartSession();
                    }
                } else {
                    connectionAttempts = 0;
                }
            } catch (Exception ex) {
                handleMatchmakingError(ex);
            }
        });
        pollingTimer.start();
    }

    /**
     * Check the status of the current game session
     */
    private void checkGameSessionStatus() {
        if (!model.isWaiting() || model.getGameSessionId() == null || isTransitioningToGame) {
            return;
        }

        try {
            // Get the GameManagerService from PlayerCORBA
            GameManagerService gameManagerService = PlayerCORBA.getInstance().getGameManagerService();

            // Get all active game sessions
            GameSession[] sessions = gameManagerService.listActiveGameSessions();
            boolean foundSession = false;

            // Find our session
            for (GameSession session : sessions) {
                if (session.gameId.equals(model.getGameSessionId())) {
                    foundSession = true;

                    // Update the session information in the view
                    view.updateStatus(session.sessionStatus);
                    view.updatePlayersList(session.playerUsernames);

                    // Debug: Log session status changes
                    System.out.println("[LobbyController] Session " + session.gameId +
                            " Status: " + session.sessionStatus +
                            " Players: " + String.join(", ", session.playerUsernames));

                    // Check if player is in this session
                    boolean playerInSession = false;
                    for (String player : session.playerUsernames) {
                        if (player.equals(model.getUsername())) {
                            playerInSession = true;
                            break;
                        }
                    }

                    if (!playerInSession) {
                        System.out.println("[LobbyController] WARNING: Player " + model.getUsername() +
                                " not found in session player list!");
                        view.updateWaitingMessage("ERROR: You are not properly connected to this session.");
                        restartSession();
                        return;
                    }

                    if ("WAITING".equals(session.sessionStatus)) {
                        if (session.playerUsernames.length > 1) {
                            view.updateWaitingMessage("Opponent found! Waiting for game to start...");
                        } else {
                            view.updateWaitingMessage("Waiting for opponent to join...");
                        }
                    } else if ("PLAYING".equals(session.sessionStatus)) {
                        // Prevent multiple transitions
                        if (!isTransitioningToGame) {
                            isTransitioningToGame = true;
                            view.updateWaitingMessage("Game starting!");

                            // Debug: Log transition to game
                            System.out.println("[LobbyController] Transitioning to game for player " +
                                    model.getUsername() + " with session " + session.gameId);

                            // Add a small delay to ensure both players transition properly
                            Timer startGameTimer = new Timer(1500, evt -> navigateToGameScreen());
                            startGameTimer.setRepeats(false);
                            startGameTimer.start();
                        }
                        return;
                    } else if ("ENDED".equals(session.sessionStatus)) {
                        view.updateWaitingMessage("Game session ended. Reconnecting...");
                        // Session ended, try to join a new one
                        restartSession();
                        return;
                    }
                }
            }

            if (!foundSession) {
                connectionAttempts++;
                if (connectionAttempts >= MAX_CONNECTION_ATTEMPTS) {
                    view.updateWaitingMessage("Game session lost. Reconnecting...");
                    restartSession();
                } else {
                    // Not enough players, show notification and do not start
                    view.updateWaitingMessage("No opponent found within " + (matchmakingTimeout/1000) + " seconds. Please try again.");
                    view.showError("No opponent found within " + (matchmakingTimeout/1000) + " seconds. Please try again.");
                    view.updateStatus("TIMEOUT");

                    // Add a button to return to main menu instead of automatically returning
                    view.addMainMenuButton(evt -> {
                        view.dispose();
                        new UserMainController(model.getUsername()).showMainView();
                    });
                }
            } else {
                // Reset counter if we found the session
                connectionAttempts = 0;
            }
        } catch (Exception e) {
            connectionAttempts++;
            view.updateStatus("ERROR");
            view.updateWaitingMessage("Error: " + e.getMessage());
            System.err.println("[LobbyController] Error in checkGameSessionStatus: " + e.getMessage());
            e.printStackTrace();

            if (connectionAttempts >= MAX_CONNECTION_ATTEMPTS) {
                restartSession();
            }
        }
    }

    /**
     * Restart the game session process
     */
    private void restartSession() {
        // First stop all ongoing waiting processes
        stopWaiting();

        // Make sure we're not trying to transition to game
        isTransitioningToGame = false;

        // Reset game session ID to ensure a clean start
        System.out.println("[LobbyController] Restarting session for player " + model.getUsername());
        model.setGameSessionId(null);

        // Reset the CORBA connection
        completeCorbaReset();

        // Update UI
        view.updateWaitingMessage("Reconnecting to game server...");
        view.updateStatus("CONNECTING");

        // Remove any buttons from previous errors to avoid duplicates
        view.removeRestartButton();
        view.removeMainMenuButton();

        // Wait a moment before trying to reconnect
        Timer reconnectTimer = new Timer(2000, evt -> {
            // Do a final reset and check before restarting
            completeCorbaReset();

            // Start waiting again
            startWaiting();
        });
        reconnectTimer.setRepeats(false);
        reconnectTimer.start();
    }

    /**
     * Navigate to the game screen when the game starts
     */
    private void navigateToGameScreen() {
        // Save the game session ID before stopping waiting (which might reset it)
        String gameSessionId = model.getGameSessionId();
        String username = model.getUsername();

        // Log transition information
        System.out.println("[LobbyController] About to navigate to game screen. Player: " +
                username + ", Session: " + gameSessionId);

        // Stop waiting (this cleans up resources but also resets the game session ID)
        stopWaiting();

        // We need to explicitly pass the saved session ID to the game controller
        // because stopWaiting() nullifies it in the model
        System.out.println("[LobbyController] Navigating to game screen. Player: " +
                username + ", Session: " + gameSessionId);

        view.dispose();

        // Navigate to the game screen with the saved session ID
        SwingUtilities.invokeLater(() -> {
            GameController gameController = new GameController(username, gameSessionId);
            gameController.showGameView();
        });
    }

    private void startCountdown() {
        countdownSeconds = matchmakingTimeout / 1000;
        isCountdownActive = true;

        // Update the countdown display immediately
        updateCountdownMessage();

        // Stop any existing timer
        stopCountdown();

        // Create a new countdown timer with proper sync to the matchmaking timer
        countdownTimer = new Timer(1000, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                countdownSeconds--;

                // Only update UI if we're still actively waiting
                if (isCountdownActive) {
                    updateCountdownMessage();
                }

                // Only end when we've truly reached zero
                if (countdownSeconds <= 0) {
                    stopCountdown();

                    // Check if there are at least 2 players in the session
                    try {
                        GameManagerService gameManagerService = PlayerCORBA.getInstance().getGameManagerService();
                        GameSession[] sessions = gameManagerService.listActiveGameSessions();
                        for (GameSession session : sessions) {
                            if (session.gameId.equals(model.getGameSessionId())) {
                                if (session.playerUsernames.length >= 2) {
                                    if (!isTransitioningToGame) {
                                        isTransitioningToGame = true;
                                        navigateToGameScreen();
                                    }
                                } else {
                                    // IMPORTANT: Wait until the full timeout has passed
                                    long elapsedTime = System.currentTimeMillis() - matchmakingStartTime;

                                    // Only show timeout error if we're truly done
                                    if (elapsedTime >= matchmakingTimeout) {
                                        // Not enough players, show notification and do not start
                                        view.updateWaitingMessage("No opponent found within " + (matchmakingTimeout/1000) + " seconds. Please try again.");
                                        view.showError("No opponent found within " + (matchmakingTimeout/1000) + " seconds. Please try again.");
                                        view.updateStatus("TIMEOUT");

                                        // Add a button to return to main menu instead of automatically returning
                                        view.addMainMenuButton(evt -> {
                                            view.dispose();
                                            new UserMainController(model.getUsername()).showMainView();
                                        });
                                    } else {
                                        // We're not truly at timeout yet, just keep waiting
                                        System.out.println("[LobbyController] Suppressing premature timeout at: " + elapsedTime + "ms of " + matchmakingTimeout + "ms");

                                        // Reset countdown to continue waiting
                                        countdownSeconds = 1;
                                        startCountdown();
                                    }
                                }
                                break;
                            }
                        }
                    } catch (Exception ex) {
                        // Log but don't show error to user unless we truly timed out
                        System.err.println("[LobbyController] Error checking session players: " + ex.getMessage());

                        long elapsedTime = System.currentTimeMillis() - matchmakingStartTime;
                        if (elapsedTime >= matchmakingTimeout) {
                            view.showError("Error checking session players: " + ex.getMessage());
                            view.updateWaitingMessage("Error checking session players. Please try again.");
                            view.updateStatus("ERROR");
                        }
                    }
                }
            }
        });
        countdownTimer.start();
    }

    private void stopCountdown() {
        isCountdownActive = false;
        if (countdownTimer != null) {
            countdownTimer.stop();
            countdownTimer = null;
        }
        view.hideCountdown();
        view.hideMatchmakingTimer(); // Also hide matchmaking timer
    }

    private void updateCountdownMessage() {
        try {
            // Get the current game session from server
            GameManagerService gameManagerService = PlayerCORBA.getInstance().getGameManagerService();
            GameSession[] sessions = gameManagerService.listActiveGameSessions();

            // Find our session
            for (GameSession session : sessions) {
                if (session.gameId.equals(model.getGameSessionId())) {
                    // Parse the server's timestamp
                    String startTimeStr = session.startTime; // e.g., "2025-05-19 12:34:56.0"
                    java.time.LocalDateTime startTime = java.time.LocalDateTime.parse(
                            startTimeStr.replace(".0", ""),
                            java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
                    );
                    java.time.LocalDateTime now = java.time.LocalDateTime.now();
                    long elapsed = java.time.Duration.between(startTime, now).getSeconds();
                    int secondsLeft = matchmakingTimeout / 1000 - (int) elapsed;

                    // Ensure we don't show negative time
                    secondsLeft = Math.max(0, secondsLeft);

                    if (secondsLeft > 0) {
                        // Display both the waiting message and the prominent timer
                        view.updateWaitingMessage("Waiting for opponent...");
                        view.showMatchmakingTimer(secondsLeft);
                    } else {
                        view.updateWaitingMessage("meow not found.");
                        view.updateStatus("TIMEOUT");
                        view.hideMatchmakingTimer();
                        stopPolling();
                    }
                    return;
                }
            }
        } catch (Exception e) {
            System.err.println("[LobbyController] Error updating countdown: " + e.getMessage());
            // Fall back to local time if server sync fails
            long elapsedTime = System.currentTimeMillis() - matchmakingStartTime;
            long timeLeft = matchmakingTimeout - elapsedTime;
            int secondsLeft = (int) Math.ceil(timeLeft / 1000.0);
            secondsLeft = Math.max(0, secondsLeft);

            if (secondsLeft > 0) {
                view.updateWaitingMessage("Waiting for opponent...");
                view.showMatchmakingTimer(secondsLeft);
            } else {
                view.updateWaitingMessage("meow not found.");
                view.updateStatus("TIMEOUT");
                view.hideMatchmakingTimer();
                stopPolling();
            }
        }
    }

    private void stopPolling() {
        if (pollingTimer != null) {
            pollingTimer.stop();
            pollingTimer = null;
        }
        // Make sure timer is hidden when polling stops
        view.hideMatchmakingTimer();
    }

    /**
     * Fetches the current matchmaking timeout value from the admin service
     */
    private void fetchMatchmakingTimeout() {
        try {
            short waitTimeInSeconds = AdminCORBA.getInstance().getAdminService().getWaitTime();
            int newTimeout = waitTimeInSeconds * 1000;
            if (waitTimeInSeconds > 0 && newTimeout != matchmakingTimeout) {
                // Update matchmakingTimeout
                matchmakingTimeout = newTimeout;
                System.out.println("[LobbyController] Updated matchmaking timeout: " + matchmakingTimeout/1000 + " seconds");
                // Reset matchmakingStartTime to now
                matchmakingStartTime = System.currentTimeMillis();
                // Reset countdownSeconds and restart countdown
                countdownSeconds = matchmakingTimeout / 1000;
                // Restart countdown timer if active
                if (isCountdownActive) {
                    stopCountdown();
                    startCountdown();
                }
                // Update timer display immediately
                view.showMatchmakingTimer(countdownSeconds);
            }
        } catch (Exception e) {
            System.err.println("[LobbyController] Error fetching matchmaking timeout: " + e.getMessage());
            // Keep using the existing timeout value
        }
    }

    private void handleMatchmakingError(Exception e) {
        model.setWaiting(false);
        String errorMessage = e.getMessage();

        // Log original error completely
        System.err.println("[LobbyController] Original matchmaking error: " + errorMessage);
        e.printStackTrace();

        // Check specifically for CORBA BAD_PARAM errors
        boolean isCorbaParamError =
                (errorMessage != null &&
                        (errorMessage.contains("BAD_PARAM") ||
                                errorMessage.contains("nullParam") ||
                                errorMessage.contains("minor code: 201")));

        // Check specifically for timeout errors
        boolean isTimeoutError =
                (errorMessage != null &&
                        (errorMessage.contains("No opponent found") ||
                                errorMessage.contains("timeout") ||
                                errorMessage.contains("Matchmaking timeout")));

        // Stop all active timers
        stopPolling();
        stopCountdown();

        if (isCorbaParamError) {
            System.err.println("[LobbyController] Detected CORBA parameter error, attempting specialized recovery");

            // For CORBA parameter errors, use a direct restart approach with a guaranteed valid username
            try {
                // First ensure complete cleanup
                completeCorbaReset();

                // Important: Stop all timers and activity
                if (pollingTimer != null) {
                    pollingTimer.stop();
                    pollingTimer = null;
                }

                if (countdownTimer != null) {
                    countdownTimer.stop();
                    countdownTimer = null;
                }

                // Create a fresh username that avoids CORBA issues
                String recoveryUsername = "player" + Math.abs((int)(System.nanoTime() % 10000));
                model.setUsername(recoveryUsername);
                System.out.println("[LobbyController] Using recovery username: " + recoveryUsername);

                // IMPORTANT: Always reset the session ID to force new matchmaking
                model.setGameSessionId(null);

                // Clear other state that might cause issues
                isTransitioningToGame = false;
                connectionAttempts = 0;

                // Show recovery message
                view.updateWaitingMessage("No meow found");
                view.updateStatus("RECOVERY");

                // Add a restart button with proper cleanup
                view.addRestartButton(evt -> {
                    // Remove buttons first to avoid duplicates
                    view.removeRestartButton();
                    view.removeMainMenuButton();

                    // Do a complete reset before starting fresh
                    stopWaiting();
                    completeCorbaReset();
                    startWaiting();
                });

                // Also add a main menu button
                view.addMainMenuButton(evt -> {
                    stopWaiting();
                    completeCorbaReset();
                    view.dispose();

                    SwingUtilities.invokeLater(() -> {
                        new UserMainController(recoveryUsername).showMainView();
                    });
                });

                return;
            } catch (Exception ex) {
                System.err.println("[LobbyController] Recovery attempt failed: " + ex.getMessage());
                // Fall through to standard error handling
            }
        } else if (isTimeoutError) {
            // This is a known timeout case - the most common rematchmaking scenario
            System.out.println("[LobbyController] Handling matchmaking timeout error");
            errorMessage = "No opponent found within " + (matchmakingTimeout/1000) + " seconds. Please try again.";
            view.showError(errorMessage);
            view.updateWaitingMessage("No meow found");
            view.updateStatus("TIMEOUT");

            // Reset the game session ID and clear any stale references
            model.setGameSessionId(null);

            // Try to explicitly force session cleanup in the server
            try {
                GameManagerService gameManagerService = PlayerCORBA.getInstance().getGameManagerService();
                if (gameManagerService != null) {
                    // Get all active sessions
                    GameSession[] sessions = gameManagerService.listActiveGameSessions();

                    // Look for any sessions with this player and flag them as stale
                    for (GameSession session : sessions) {
                        for (String playerName : session.playerUsernames) {
                            if (playerName.equals(model.getUsername())) {
                                System.out.println("[LobbyController] Cleanup: Found session with player: " +
                                        session.gameId + " - marking as stale");

                                // We don't have direct session cleanup, but we can at least avoid
                                // using this session ID again to prevent problems with rematchmaking
                                if (session.gameId.equals(model.getGameSessionId())) {
                                    model.setGameSessionId(null);
                                }
                            }
                        }
                    }
                }
            } catch (Exception ex) {
                // Just log, don't interrupt error handling
                System.err.println("[LobbyController] Error during session cleanup in error handler: " + ex.getMessage());
            }

            // Force complete CORBA cleanup with fresh connection
            completeCorbaReset();

            // Add a restart button instead of returning to main menu
            view.addRestartButton(evt -> {
                // Remove buttons first to avoid duplicates
                view.removeRestartButton();
                view.removeMainMenuButton();

                // Complete cleanup
                stopWaiting();
                completeCorbaReset();
                // Start fresh matchmaking
                startWaiting();
            });

            // Also add a button to return to main menu with explicit cleanup
            view.addMainMenuButton(event -> {
                // Make sure to stop all timers and listeners
                stopWaiting();

                // Ensure the matchmaking state is completely reset
                isTransitioningToGame = false;
                isCountdownActive = false;
                connectionAttempts = 0;

                // Force a complete CORBA reset before navigating away
                try {
                    System.out.println("[LobbyController] Final cleanup before returning to main menu");
                    completeCorbaReset();
                } catch (Exception ex) {
                    System.err.println("[LobbyController] Error during final cleanup: " + ex.getMessage());
                }

                // Dispose the view to prevent memory leaks
                view.dispose();

                // Create a completely new controller to avoid state problems
                SwingUtilities.invokeLater(() -> {
                    try {
                        // Insert a delay to ensure cleanup completes
                        Thread.sleep(500);
                    } catch (InterruptedException ie) {
                        // Ignore
                    }

                    // Create new controller with fresh state
                    UserMainController mainController = new UserMainController(model.getUsername());
                    mainController.showMainView();
                });
            });
            return;
        }

        // Standard error handling for other errors
        // Calculate elapsed time precisely
        long elapsedTime = System.currentTimeMillis() - matchmakingStartTime;

        // Check if this might be a timeout error
        if (elapsedTime >= matchmakingTimeout) {
            errorMessage = "No opponent found within " + (matchmakingTimeout/1000) + " seconds. Please try again.";
            System.out.println("[LobbyController] Showing timeout error after elapsed: " + elapsedTime + "ms, timeout: " + matchmakingTimeout + "ms");
            view.showError(errorMessage);
            view.updateWaitingMessage("No meow found");
            view.updateStatus("TIMEOUT");

            // Reset the game session ID and clear any stale references
            model.setGameSessionId(null);

            // Force complete CORBA cleanup with fresh connection
            completeCorbaReset();

            // Add a restart button instead of returning to main menu
            view.addRestartButton(evt -> {
                // Remove buttons first to avoid duplicates
                view.removeRestartButton();
                view.removeMainMenuButton();

                // Complete cleanup
                stopWaiting();
                completeCorbaReset();
                // Start fresh matchmaking
                startWaiting();
            });

            // Also add a button to return to main menu with explicit cleanup
            view.addMainMenuButton(event -> {
                // Make sure to stop all timers and listeners
                stopWaiting();

                // Ensure the matchmaking state is completely reset
                isTransitioningToGame = false;
                isCountdownActive = false;
                connectionAttempts = 0;

                // Force a complete CORBA reset before navigating away
                try {
                    System.out.println("[LobbyController] Final cleanup before returning to main menu");
                    completeCorbaReset();
                } catch (Exception ex) {
                    System.err.println("[LobbyController] Error during final cleanup: " + ex.getMessage());
                }

                // Dispose the view to prevent memory leaks
                view.dispose();

                // Create a completely new controller to avoid state problems
                SwingUtilities.invokeLater(() -> {
                    try {
                        // Insert a delay to ensure cleanup completes
                        Thread.sleep(500);
                    } catch (InterruptedException ie) {
                        // Ignore
                    }

                    // Create new controller with fresh state
                    UserMainController mainController = new UserMainController(model.getUsername());
                    mainController.showMainView();
                });
            });
        } else if (errorMessage != null && errorMessage.contains("Matchmaking timeout")) {
            // IMPORTANT: Suppress the error popup for timeout errors if we haven't truly exceeded the timeout
            System.err.println("[LobbyController] SUPPRESSING premature timeout error at " + elapsedTime + "ms (timeout: " + matchmakingTimeout + "ms)");
            // Continue waiting instead of showing error
            return;
        } else {
            view.showError("Failed to join game session: " + errorMessage);
            view.updateWaitingMessage("No meow found");
            view.updateStatus("RETRY");

            // Reset the game session ID to ensure we don't have stale references
            model.setGameSessionId(null);

            // Force CORBA cleanup after any error with complete reset
            completeCorbaReset();

            // Add a retry button that does proper cleanup
            view.addRestartButton(evt -> {
                // Remove buttons first to avoid duplicates
                view.removeRestartButton();
                view.removeMainMenuButton();

                // Complete cleanup
                stopWaiting();
                completeCorbaReset();
                // Start new matchmaking
                startWaiting();
            });
        }

        System.err.println("[LobbyController] Error in matchmaking: " + errorMessage);
    }

    /**
     * Helper method to convert byte array to hex string for debugging
     */
    private String bytesToHex(byte[] bytes) {
        StringBuilder result = new StringBuilder();
        for (byte b : bytes) {
            result.append(String.format("%02X ", b));
        }
        return result.toString();
    }
}
