package Server_Java.implementations;

import Server_Java.dbobj.WordServiceDAO;
import Server_Java.dbobj.GameServiceDAO;
import Server_Java.dbobj.GameManagerDAO;
import Server_Java.dbobj.AdminServiceDAO;
import service.GameServicePOA;
import service.NoOpponentFound;
import service.GameNotFound;
import service.InvalidGuess;
import service.WordMaskInfo;
import service.GameSession;

import java.util.UUID;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Arrays;
import java.util.Timer;
import java.util.TimerTask;

public class GameServiceImpl extends GameServicePOA {
    private static final short MAX_GUESSES = 5;
    private static final Map<String, Map<String, Set<Character>>> playerGuessedLetters = new ConcurrentHashMap<>();
    private static final Map<String, Map<String, Integer>> playerIncorrectGuesses = new ConcurrentHashMap<>();
    
    // Add timer management for round timeouts
    private static final Map<String, Timer> roundTimers = new ConcurrentHashMap<>();
    private static final Map<String, Long> roundStartTimes = new ConcurrentHashMap<>();

    @Override
    public void requestToJoinGame(String username) throws NoOpponentFound {
        // Find an available game session or create a new one
        boolean joined = false;
        
        // First, clean up any stale sessions
        try {
            GameManagerDAO.cleanupOrphanedSessions();
        } catch (Exception e) {
            System.err.println("[GameServiceImpl] Error cleaning up orphaned sessions: " + e.getMessage());
        }
        
        // Get active sessions after cleanup
        List<GameSession> sessions = Arrays.asList(GameManagerDAO.listActiveGameSessions());
        System.out.println("[GameServiceImpl] Found " + sessions.size() + " active sessions for matchmaking");
        
        // Try to join an existing waiting session
        for (GameSession session : sessions) {
            if ("WAITING".equals(session.sessionStatus)) {
                try {
                    System.out.println("[GameServiceImpl] Attempting to add " + username + " to session: " + session.gameId);
                    GameServiceDAO.addPlayerToGame(session.gameId, username);
                    // Update status to PLAYING since we have two players now
                    GameServiceDAO.updateGameStatus(session.gameId, "PLAYING");
                    
                    // Get a random word for this game
                    String word = WordServiceDAO.getRandomWord(session.gameId);
                    if (word != null) {
                        GameServiceDAO.setWordForGame(session.gameId, word);
                        System.out.println("[GameServiceImpl] Set word for game: " + session.gameId);
                        
                        // Initialize game state for this session
                        initializeGameState(session.gameId);
                    }
                    
                    joined = true;
                    System.out.println("[GameServiceImpl] Successfully added " + username + " to session: " + session.gameId);
                    break;
                } catch (NoOpponentFound e) {
                    // This session might not be available, try the next one
                    System.out.println("[GameServiceImpl] Failed to add to session: " + e.getMessage());
                    continue;
                }
            }
        }

        if (!joined) {
            // Create new game session using the GameManagerDAO to ensure consistency
            String gameId = GameManagerDAO.createGameSession(username);
            if (gameId == null) {
                // Fallback to direct creation if the manager method fails
                gameId = UUID.randomUUID().toString();
                System.out.println("[GameServiceImpl] Creating new game session: " + gameId + " for " + username);
                GameManagerDAO.createGameSession(username);
                
                // Initialize game state for this session
                initializeGameState(gameId);
            }
            
            // Get the configured wait time
            short waitTimeInSeconds = AdminServiceDAO.getWaitTime();
            if (waitTimeInSeconds <= 0) waitTimeInSeconds = 10; // Default to 10 seconds
            
            throw new NoOpponentFound("No opponent found. Waiting for " + waitTimeInSeconds + " seconds for another player to join.");
        }
    }

    @Override
    public WordMaskInfo getWordMask(String username) throws GameNotFound {
        // Find the game session for this user
        String gameId = findGameIdForUser(username);
        if (gameId == null) {
            throw new GameNotFound("No active game found for user: " + username);
        }

        try {
            // Get the game session to check the current round
            GameSession session = GameServiceDAO.getGameSession(gameId);
            
            try {
                // Try to get the word for the current round
                String word = GameServiceDAO.getWordForGame(gameId);
                
                // If we reach here, word exists for the current round
                return createWordMaskInfo(gameId, word, username);
            } catch (GameNotFound e) {
                // No word found for the current round - assign a new word
                System.out.println("[GameServiceImpl] No word found for round " + 
                                  "in game " + gameId + " - getting a new word");
                
                // Get a new random word for this round
                String word = WordServiceDAO.getRandomWord(gameId);
                if (word != null) {
                    // Set the word for this round
                    GameServiceDAO.setWordForGame(gameId, word);
                    System.out.println("[GameServiceImpl] Set word '" + word + "' for game: " + gameId);
                    
                    // Reset guessed letters for the new round
                    resetGuessedLettersForGame(gameId);
                    
                    // Start a new round timer for this round
                    startRoundTimer(gameId);
                    
                    // Return the mask for the new word
                    return createWordMaskInfo(gameId, word, username);
                } else {
                    throw new GameNotFound("Failed to assign a word for the current round");
                }
            }
        } catch (Exception e) {
            System.err.println("[GameServiceImpl] Error getting word mask: " + e.getMessage());
            e.printStackTrace();
            throw new GameNotFound("Error getting word mask: " + e.getMessage());
        }
    }

    @Override
    public void submitGuess(String username, char guessedLetter) throws InvalidGuess, GameNotFound {
        // Find the game session for this user
        String gameId = findGameIdForUser(username);
        if (gameId == null) {
            throw new GameNotFound("No active game found for user: " + username);
        }

        try {
            // Get the current word for this game
            String word = GameServiceDAO.getWordForGame(gameId);
            if (word == null) {
                throw new GameNotFound("No word found for game: " + gameId);
            }

            // Get or create the set of guessed letters for this specific player
            Set<Character> guessedLetters = getGuessedLetters(gameId, username);
            
            // Convert guess to uppercase for consistency
            char upperGuess = Character.toUpperCase(guessedLetter);
            
            // Check if letter was already guessed by THIS player
            if (guessedLetters.contains(upperGuess)) {
                throw new InvalidGuess("Letter '" + upperGuess + "' was already guessed by you");
            }
            
            // Add the guess to the set of guessed letters for this player
            guessedLetters.add(upperGuess);
            
            // Check if the guess is correct
            boolean correctGuess = false;
            for (int i = 0; i < word.length(); i++) {
                if (Character.toUpperCase(word.charAt(i)) == upperGuess) {
                    correctGuess = true;
                    break;
                }
            }
            
            // If incorrect, increment the incorrect guess count for THIS player
            if (!correctGuess) {
                incrementIncorrectGuesses(gameId, username);
            }
            
            // Update the masked word with the new guess (show letters this player has guessed)
            StringBuilder maskedWord = new StringBuilder();
            for (int i = 0; i < word.length(); i++) {
                char c = word.charAt(i);
                if (guessedLetters.contains(Character.toUpperCase(c))) {
                    maskedWord.append(c);
                } else {
                    maskedWord.append("_");
                }
            }
            
            // Check if THIS player has won or lost
            if (!maskedWord.toString().contains("_")) {
                // All letters guessed by THIS player - game won
                GameServiceDAO.updateGameStatus(gameId, "PLAYING");  // Keep it as PLAYING until the round is officially over
                System.out.println("[GameServiceImpl] Game " + gameId + " has been won by " + username + "!");
                
                // Stop the round timer since someone won
                stopRoundTimer(gameId);
                
                // Mark the word as guessed in the database
                WordServiceDAO.markWordAsGuessed(gameId);
                
                // Mark the round as guessed in the database
                GameServiceDAO.markRoundGuessed(gameId, GameServiceDAO.getCurrentRoundNumber(gameId), username);
                
                // REMOVED: Let the client handle round advancement
                // The client will call forceRoundCompletionForAllPlayers
            } else if (calculateRemainingGuesses(gameId, username) <= 0) {
                // No more guesses left for THIS player - game lost for this player only
                GameServiceDAO.updateGameStatus(gameId, "PLAYING");  // Keep it as PLAYING until the round is officially over
                System.out.println("[GameServiceImpl] Player " + username + " ran out of guesses in game " + gameId + " - waiting for other players");
                
                // DO NOT increment round when only one player runs out of guesses
                // The round should continue for other players until:
                // 1. Someone wins the word, OR
                // 2. ALL players run out of guesses, OR
                // 3. Timer expires
                
                // Check if ALL players are out of guesses (only then advance round)
                if (areAllPlayersOutOfGuesses(gameId)) {
                    System.out.println("[GameServiceImpl] ALL players ran out of guesses in game " + gameId + " - advancing round");
                    
                    // Stop the round timer since all players are out of guesses
                    stopRoundTimer(gameId);
                    
                    // REMOVED: Let the client handle round advancement
                    // The client will call forceRoundCompletionForAllPlayers
                }
            }
            
        } catch (GameNotFound e) {
            throw e;
        } catch (Exception e) {
            System.err.println("[GameServiceImpl] Error processing guess: " + e.getMessage());
            e.printStackTrace();
            throw new InvalidGuess("Error processing guess: " + e.getMessage());
        }
    }

    @Override
    public short getRemainingGuesses(String username) throws GameNotFound {
        String gameId = findGameIdForUser(username);
        if (gameId == null) {
            throw new GameNotFound("No active game found for user: " + username);
        }
        return calculateRemainingGuesses(gameId, username);
    }

    @Override
    public String getGameStatus(String username) throws GameNotFound {
        String gameId = findGameIdForUser(username);
        if (gameId == null) {
            throw new GameNotFound("No active game found for user: " + username);
        }
        GameSession session = GameServiceDAO.getGameSession(gameId);
        return session.sessionStatus;
    }

    private String findGameIdForUser(String username) {
        List<GameSession> sessions = Arrays.asList(GameManagerDAO.listActiveGameSessions());
        for (GameSession session : sessions) {
            for (String player : session.playerUsernames) {
                if (player.equals(username)) {
                    return session.gameId;
                }
            }
        }
        return null;
    }

    /**
     * Initialize or reset game state for a session
     */
    private void initializeGameState(String gameId) {
        // Clear any existing guessed letters for this game
        playerGuessedLetters.put(gameId, new ConcurrentHashMap<>());
        // Reset incorrect guesses
        playerIncorrectGuesses.put(gameId, new ConcurrentHashMap<>());
        
        // Start round timer for this game
        startRoundTimer(gameId);
        
        System.out.println("[GameServiceImpl] Initialized game state for session: " + gameId);
    }

    /**
     * Start a timer for round timeout
     */
    private void startRoundTimer(String gameId) {
        // Cancel any existing timer for this game
        stopRoundTimer(gameId);
        
        try {
            // Get round duration from configuration
            short roundDuration = AdminServiceDAO.getRoundTime();
            if (roundDuration <= 0) roundDuration = 30; // Default to 30 seconds
            
            // Record start time
            roundStartTimes.put(gameId, System.currentTimeMillis());
            
            // Create and start timer
            Timer timer = new Timer();
            timer.schedule(new TimerTask() {
                @Override
                public void run() {
                    handleRoundTimeout(gameId);
                }
            }, roundDuration * 1000L); // Convert to milliseconds
            
            roundTimers.put(gameId, timer);
            System.out.println("[GameServiceImpl] Started round timer for game " + gameId + " with duration " + roundDuration + " seconds");
            
        } catch (Exception e) {
            System.err.println("[GameServiceImpl] Error starting round timer for game " + gameId + ": " + e.getMessage());
        }
    }

    /**
     * Stop the round timer for a game
     */
    private void stopRoundTimer(String gameId) {
        Timer timer = roundTimers.remove(gameId);
        if (timer != null) {
            timer.cancel();
            System.out.println("[GameServiceImpl] Stopped round timer for game " + gameId);
        }
        roundStartTimes.remove(gameId);
    }

    /**
     * Handle round timeout
     */
    private void handleRoundTimeout(String gameId) {
        try {
            System.out.println("[GameServiceImpl] Round timeout for game " + gameId + " - advancing round");
            
            // Get the current round before incrementing
            int currentRound = GameServiceDAO.getCurrentRoundNumber(gameId);
            // Explicitly increment the round (this will also create a new word row)
            GameServiceDAO.incrementGameRound(gameId);
            // Force round completion for all players (mark as timed out, etc.)
            GameServiceDAO.forceRoundCompletionForAllPlayers(gameId, currentRound);
            
            // Optionally, get a new word for the next round (should be handled by incrementGameRound)
            // WordServiceDAO.getNewWordForNextRound(gameId);
            
            // Reset guessed letters for the new round
            resetGuessedLettersForGame(gameId);
            
            // Clean up timer
            roundTimers.remove(gameId);
            roundStartTimes.remove(gameId);
            
        } catch (Exception e) {
            System.err.println("[GameServiceImpl] Error handling round timeout for game " + gameId + ": " + e.getMessage());
        }
    }

    /**
     * Get remaining guesses for a specific game ID
     */
    private short calculateRemainingGuesses(String gameId, String username) {
        int incorrectGuesses = playerIncorrectGuesses.getOrDefault(gameId, new ConcurrentHashMap<>()).getOrDefault(username, 0);
        short remaining = (short)(MAX_GUESSES - incorrectGuesses);
        return remaining < 0 ? 0 : remaining;
    }

    /**
     * Increment the incorrect guesses count for a game
     */
    private void incrementIncorrectGuesses(String gameId, String username) {
        Map<String, Integer> playerGuesses = playerIncorrectGuesses.computeIfAbsent(gameId, k -> new ConcurrentHashMap<>());
        int current = playerGuesses.getOrDefault(username, 0);
        playerGuesses.put(username, current + 1);
    }

    /**
     * Get the set of guessed letters for a game
     */
    private Set<Character> getGuessedLetters(String gameId, String username) {
        return playerGuessedLetters.computeIfAbsent(gameId, k -> new ConcurrentHashMap<>()).computeIfAbsent(username, k -> new HashSet<>());
    }

    /**
     * Clean up game state when a game ends or is abandoned
     * This should be called when a game session is removed or completed
     */
    public void cleanupGameState(String gameId) {
        playerGuessedLetters.remove(gameId);
        playerIncorrectGuesses.remove(gameId);
        
        // Clean up round timer
        stopRoundTimer(gameId);
        
        // Also clean up word tracking in the WordServiceDAO
        WordServiceDAO.cleanupGameWords(gameId);
        
        System.out.println("[GameServiceImpl] Cleaned up game state for session: " + gameId);
    }

    /**
     * Check if all players in a game are out of guesses
     */
    private boolean areAllPlayersOutOfGuesses(String gameId) {
        try {
            GameSession session = GameServiceDAO.getGameSession(gameId);
            for (String player : session.playerUsernames) {
                if (calculateRemainingGuesses(gameId, player) > 0) {
                    return false; // At least one player still has guesses
                }
            }
            return true; // All players are out of guesses
        } catch (Exception e) {
            System.err.println("[GameServiceImpl] Error checking if all players are out of guesses: " + e.getMessage());
            return false; // Assume not all players are out of guesses if there's an error
        }
    }

    /**
     * Create a WordMaskInfo object based on the game word and guessed letters
     */
    private WordMaskInfo createWordMaskInfo(String gameId, String word, String username) {
        // Get the guessed letters for this specific player
        Set<Character> guessedLetters = getGuessedLetters(gameId, username);
        
        // Create masked word
        StringBuilder maskedWord = new StringBuilder();
        for (int i = 0; i < word.length(); i++) {
            char c = word.charAt(i);
            if (guessedLetters.contains(Character.toUpperCase(c)) || 
                guessedLetters.contains(Character.toLowerCase(c))) {
                maskedWord.append(c);
            } else {
                maskedWord.append("_");
            }
        }
        
        // Create and return the word mask info
        WordMaskInfo info = new WordMaskInfo();
        info.maskedWord = maskedWord.toString();
        info.guessesLeft = calculateRemainingGuesses(gameId, username);
        
        // Ensure we always have MAX_GUESSES (5) guesses for a new round
        if (guessedLetters.isEmpty()) {
            info.guessesLeft = MAX_GUESSES;
        }
        
        return info;
    }
    
    /**
     * Reset guessed letters for a game when starting a new round
     */
    private void resetGuessedLettersForGame(String gameId) {
        try {
            // Get all players in the game and initialize their state
            GameSession session = GameServiceDAO.getGameSession(gameId);
            Map<String, Set<Character>> playerLetters = new ConcurrentHashMap<>();
            Map<String, Integer> playerGuesses = new ConcurrentHashMap<>();
            
            for (String player : session.playerUsernames) {
                playerLetters.put(player, new HashSet<>());
                playerGuesses.put(player, 0);
            }
            
            playerGuessedLetters.put(gameId, playerLetters);
            playerIncorrectGuesses.put(gameId, playerGuesses);
            
            // Start a new round timer for this round
            startRoundTimer(gameId);
            
            System.out.println("[GameServiceImpl] Reset guessed letters for game: " + gameId + " for all players");
        } catch (Exception e) {
            System.err.println("[GameServiceImpl] Error resetting guessed letters: " + e.getMessage());
            // Fallback to simple reset
            playerGuessedLetters.put(gameId, new ConcurrentHashMap<>());
            playerIncorrectGuesses.put(gameId, new ConcurrentHashMap<>());
            
            // Still try to start timer even if reset fails
            startRoundTimer(gameId);
        }
    }

    @Override
    public String getRoundStartTime(String gameSessionId, int roundNumber) {
        // 1. Find the gameId for this sessionId
        String getGameIdSql = "SELECT gameId FROM gameservice WHERE sessionId = ?";
        Long gameId = null;
        try (java.sql.Connection conn = Server_Java.dbconnection.DBConnect.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(getGameIdSql)) {
            ps.setString(1, gameSessionId);
            java.sql.ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                gameId = rs.getLong("gameId");
            }
        } catch (Exception e) {
            System.err.println("[GameServiceImpl] Error getting gameId: " + e.getMessage());
            return ""; // Never return null
        }
        if (gameId == null) return "";

        // --- Ensure the round row exists for this round ---
        Server_Java.dbobj.WordServiceDAO.ensureRoundRowExists(gameId, roundNumber);

        // 2. Get roundStartTime for this gameId and roundNumber
        String getStartTimeSql = "SELECT roundStartTime FROM wordservice WHERE gameId = ? AND roundNumber = ?";
        try (java.sql.Connection conn = Server_Java.dbconnection.DBConnect.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(getStartTimeSql)) {
            ps.setLong(1, gameId);
            ps.setInt(2, roundNumber);
            java.sql.ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                java.sql.Timestamp ts = rs.getTimestamp("roundStartTime");
                if (ts != null) {
                    // Return as ISO 8601 string
                    return ts.toLocalDateTime().toString();
                }
            }
        } catch (Exception e) {
            System.err.println("[GameServiceImpl] Error getting roundStartTime: " + e.getMessage());
        }
        return ""; // Never return null
    }

    @Override
    public short getRoundDuration(String gameSessionId) {
        // You can ignore sessionId if you only have one config row
        String sql = "SELECT roundTimeInSeconds FROM gameconfiguration WHERE id = 1";
        try (java.sql.Connection conn = Server_Java.dbconnection.DBConnect.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(sql)) {
            java.sql.ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getShort("roundTimeInSeconds");
            }
        } catch (Exception e) {
            System.err.println("[GameServiceImpl] Error getting round duration: " + e.getMessage());
        }
        return 30; // default fallback
    }
}