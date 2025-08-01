package Client_Java.player.controller;

import Client_Java.player.model.GameModel;
import Client_Java.player.view.GameView;
import Client_Java.player.view.components.PlayerScoresPanel;
import Server_Java.CORBA.PlayerCORBA;
import Server_Java.dbobj.AdminServiceDAO;
import Server_Java.dbobj.GameServiceDAO;
import Server_Java.dbobj.GameManagerDAO;
import service.GameService;
import service.WordMaskInfo;
import service.GameNotFound;
import service.GameManagerService;
import service.GameSession;
import service.WordService;
import service.InvalidGuess;

import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.util.*;

/**
 * GameController - Handles game logic and interaction between model and view
 */
public class GameController {
    // Model and View
    private GameModel model;
    private GameView view;

    // Services
    private GameService gameService;
    private WordService wordService;

    // Timers
    private Timer gameTimer;
    private Timer initRetryTimer;
    private java.time.LocalDateTime roundStartTime;
    private int roundDurationSeconds;

    // Game configuration
    private static final int MAX_INIT_ATTEMPTS = 5;
    private static final int MAX_GUESSES_PER_ROUND = 5;
    private static final int ROUND_TRANSITION_SECONDS = 10;

    // Game state
    private int initAttempts = 0;
    private Map<String, Integer> playerRoundsWon = new HashMap<>();
    private Set<Character> correctLetters = new HashSet<>();
    private Set<String> usedWords = new HashSet<>();  // Track words already used in this game
    private boolean isInitializingRound = false;

    // Add a timer for round sync polling
    private Timer roundSyncTimer;

    // Add a timer for game finished polling
    private Timer gameFinishedSyncTimer;

    // Prevent duplicate leaderboard win updates
    private boolean leaderboardWinUpdated = false;

    // Add to class fields
    private boolean gameOver = false;

    /**
     * Constructor initializes the model, view, and game service
     */
    public GameController(String username, String gameSessionId) {
        System.out.println("[GameController] Initializing for player: " + username + " with session: " + gameSessionId);

        // Initialize model
        this.model = new GameModel(username, gameSessionId);

        try {
            // Initialize services
            try {
                this.gameService = PlayerCORBA.getInstance().getGameService();
                if (this.gameService == null) {
                    System.err.println("[GameController] Failed to initialize GameService - null returned");
                }
            } catch (Exception gameServiceEx) {
                System.err.println("[GameController] Error initializing GameService: " + gameServiceEx.getMessage());
                gameServiceEx.printStackTrace();
                // Continue initialization even if GameService fails
            }

            try {
                this.wordService = PlayerCORBA.getInstance().getWordService();
                if (this.wordService == null) {
                    System.err.println("[GameController] Failed to initialize WordService - null returned");
                }
            } catch (Exception wordServiceEx) {
                System.err.println("[GameController] Error initializing WordService: " + wordServiceEx.getMessage());
                wordServiceEx.printStackTrace();
                // Continue initialization even if WordService fails
            }

            // Get players in this game session
            String[] players = getPlayersInSession(gameSessionId);
            if (players == null || players.length == 0) {
                players = new String[]{username}; // Fallback
            }

            // Initialize player rounds won
            for (String player : players) {
                playerRoundsWon.put(player, 0);
            }

            // Initialize view
            this.view = new GameView(players);

            // Set up view event handlers
            setupViewEventHandlers();

        } catch (Exception e) {
            System.err.println("[GameController] Error during initialization: " + e.getMessage());
            e.printStackTrace();

            // Create the view with just the current player if there was an error
            this.view = new GameView(new String[]{username});
            view.updateStatus("Error: " + e.getMessage());
        }
    }

    /**
     * Set up event handlers for the view
     */
    private void setupViewEventHandlers() {
        // Handle letter button clicks
        view.addLetterButtonListener(e -> {
            if (!model.isRoundActive()) {
                view.updateStatus("Round not active. Wait for the round to start.");
                return;
            }

            // Process the letter guess
            char letter = e.getActionCommand().charAt(0);
            handleLetterGuess(letter);
        });

        // Handle back button clicks
        view.addBackButtonListener(e -> navigateToMainMenu());
    }

    /**
     * Start the game
     */
    public void startGame() {
        SwingUtilities.invokeLater(() -> {
            // Enforce 2-5 players per lobby (client-side only)
            if (playerRoundsWon.size() < 2 || playerRoundsWon.size() > 5) {
                view.updateStatus("Lobby must have 2-5 players. Returning to main menu.");
                Timer returnTimer = new Timer(2000, e -> navigateToMainMenu());
                returnTimer.setRepeats(false);
                returnTimer.start();
                return;
            }
            try {
                GameManagerDAO.setSessionToPlayingIfReady(model.getGameSessionId());
                System.out.println("[GameController] Called setSessionToPlayingIfReady for session: " + model.getGameSessionId());
            } catch (Exception e) {
                System.err.println("[GameController] Error setting session to PLAYING: " + e.getMessage());
            }
            // Show the game view
            view.setVisible(true);
            view.updateStatus("Initializing game...");
            // Start game timer
            startGameTimer();
            // Start polling for game finished state
            startGameFinishedSyncPolling();
            // Initialize first round with a short delay
            Timer delayedInit = new Timer(500, e -> initializeGameWithRetry());
            delayedInit.setRepeats(false);
            delayedInit.start();
        });
    }

    /**
     * Get all players in the current game session
     */
    private String[] getPlayersInSession(String gameSessionId) {
        try {
            GameManagerService gameManagerService = PlayerCORBA.getInstance().getGameManagerService();
            GameSession[] sessions = gameManagerService.listActiveGameSessions();

            for (GameSession session : sessions) {
                if (session.gameId.equals(gameSessionId)) {
                    return session.playerUsernames;
                }
            }
        } catch (Exception e) {
            System.err.println("[GameController] Error getting players in session: " + e.getMessage());
        }
        return null;
    }

    /**
     * Initialize game with retry capability
     */
    private void initializeGameWithRetry() {
        // Stop any existing retry timer
        if (initRetryTimer != null) {
            initRetryTimer.stop();
        }

        // Attempt to initialize the round
        if (!initializeRound()) {
            initAttempts++;

            if (initAttempts < MAX_INIT_ATTEMPTS) {
                // Retry with exponential backoff
                int delay = 1000 * (int) Math.pow(1.5, initAttempts);
                view.updateStatus("Waiting for game data... (Attempt " + initAttempts + ")");

                initRetryTimer = new Timer(delay, e -> initializeGameWithRetry());
                initRetryTimer.setRepeats(false);
                initRetryTimer.start();
            } else {
                // Failed after max attempts
                view.updateStatus("Failed to initialize game after multiple attempts");

                // Notify the user and offer to return to menu
                view.showErrorDialog(
                        "Game Initialization Failed",
                        "Could not initialize the game. Would you like to return to the main menu?",
                        () -> navigateToMainMenu()
                );
            }
        }
    }

    /**
     * Handle letter guess
     */
    private void handleLetterGuess(char letter) {
        // Convert to uppercase for consistency
        char upperLetter = Character.toUpperCase(letter);

        // Check if the letter was already guessed
        if (model.isLetterGuessed(upperLetter)) {
            view.updateStatus("Letter '" + upperLetter + "' already guessed");
            return;
        }

        // Check if there are any guesses left
        if (model.getGuessesLeft(model.getUsername()) <= 0) {
            view.updateStatus("No guesses remaining!");
            return;
        }

        // Record the guess locally
        model.recordGuess(upperLetter);

        boolean isCorrectGuess = false;

        try {
            // Get the current game session ID
            String gameId = model.getGameSessionId();

            // Check if gameId is valid
            if (gameId == null || gameId.isEmpty()) {
                System.err.println("[GameController] Invalid game session ID for letter check");
                throw new Exception("Invalid game session ID");
            }

            // Important: Always use the server's word to ensure consistency
            String word;
            try {
                // Always try to get the word from the server first
                word = wordService.getRandomWord(gameId);
                System.out.println("[GameController] Got word directly from WordService: " + word +
                        (word != null ? " (length: " + word.length() + ")" : " (null)"));

                // Store it for future use in this round
                if (word != null && !word.isEmpty()) {
                    model.setCurrentWord(word);
                }
            } catch (Exception e) {
                // If server fetch fails, use the stored word as fallback
                if (model.hasCurrentWord()) {
                    word = model.getCurrentWord();
                    System.out.println("[GameController] Using stored word for letter check: " + word);
                } else {
                    System.err.println("[GameController] No valid word available for letter check");
                    throw new Exception("No valid word available for letter check");
                }
            }

            // Check if we got a valid word
            if (word == null || word.isEmpty()) {
                System.err.println("[GameController] No valid word available for letter check");
                throw new Exception("No valid word available for letter check");
            }

            // Check if the letter is in the word
            // Find all positions where the letter appears
            List<Integer> positions = new ArrayList<>();
            for (int i = 0; i < word.length(); i++) {
                if (Character.toUpperCase(word.charAt(i)) == upperLetter) {
                    positions.add(i);
                }
            }

            // If there are any positions, the letter is in the word
            isCorrectGuess = !positions.isEmpty();

            System.out.println("[GameController] Letter '" + upperLetter +
                    "' checked with WordService: " + (isCorrectGuess ? "correct" : "incorrect"));

            try {
                if (wordService != null) {
                    // Always try to submit to server for consistency
                    // First check if the game exists on the server to avoid GameNotFound errors
                    boolean gameExists = checkGameExistsOnServer();

                    if (gameExists) {
                        try {
                            gameService.submitGuess(model.getUsername(), upperLetter);

                            // Try to update word mask from server
                            if (!updateWordMask()) {
                                // If server update fails, handle locally
                                if (isCorrectGuess) {
                                    updateLocalWordMask(upperLetter, positions);
                                }
                            }
                        } catch (service.InvalidGuess ig) {
                            // InvalidGuess should NOT cause round advancement
                            // This usually means the letter was already guessed or game state is invalid
                            System.err.println("[GameController] InvalidGuess exception: " + ig.getMessage());
                            
                            // Check if this is because the letter was already guessed (likely by another player)
                            if (ig.getMessage() != null && ig.getMessage().contains("already guessed")) {
                                System.out.println("[GameController] Letter already guessed by another player, treating as already guessed locally");
                                // Mark the letter as guessed locally without affecting game state
                                model.recordGuess(upperLetter);
                                view.updateGuessedLetters(model.getGuessedLetters());
                                view.disableLetterButton(upperLetter, false); // Assume incorrect since it was already guessed
                                return; // Exit early, don't process further
                            }
                            
                            // Handle locally without affecting server state
                            if (isCorrectGuess) {
                                updateLocalWordMask(upperLetter, positions);
                            }
                        } catch (GameNotFound gnf) {
                            // Game was found during check but is now gone - silent fallback to local handling
                            if (isCorrectGuess) {
                                updateLocalWordMask(upperLetter, positions);
                            }
                        } catch (Exception e) {
                            System.err.println("[GameController] Error submitting guess to server: " + e.getMessage());
                            // Continue anyway with local handling
                            if (isCorrectGuess) {
                                updateLocalWordMask(upperLetter, positions);
                            }
                        }
                    } else {
                        // Game doesn't exist on server, handle locally without showing error messages
                        if (isCorrectGuess) {
                            updateLocalWordMask(upperLetter, positions);
                        }
                    }
                } else {
                    // No WordService available, handle locally
                    if (isCorrectGuess) {
                        updateLocalWordMask(upperLetter, positions);
                    }
                }
            } catch (Exception e) {
                System.err.println("[GameController] Error checking game existence: " + e.getMessage());
                // Fall back to local handling
                if (isCorrectGuess) {
                    updateLocalWordMask(upperLetter, positions);
                }
            }

            // Update the UI
            view.updateGuessedLetters(model.getGuessedLetters());
            view.disableLetterButton(upperLetter, isCorrectGuess);

            if (isCorrectGuess) {
                correctLetters.add(upperLetter);
            } else {
                model.decrementGuessesLeft(model.getUsername());
                view.updateGuessesLeft(model.getGuessesLeft(model.getUsername()));
                view.incorrectGuess(upperLetter);
            }

            // Check if round is over
            checkRoundStatus();

        } catch (Exception e) {
            System.err.println("[GameController] Error processing guess: " + e.getMessage());
            view.updateStatus("Error: " + e.getMessage());
        }
    }

    // Helper method to update the word mask locally when server fails
    private void updateLocalWordMask(char letter, List<Integer> positions) {
        if (positions == null || positions.isEmpty()) {
            return;
        }

        // Get the current masked word
        String currentMask = model.getMaskedWord();
        if (currentMask == null || currentMask.isEmpty()) {
            return;
        }

        // Create a new mask with the letter revealed
        StringBuilder newMask = new StringBuilder(currentMask);
        for (int position : positions) {
            if (position >= 0 && position < newMask.length()) {
                newMask.setCharAt(position, letter);
            }
        }

        // Update the model with this new mask
        WordMaskInfo wordMaskInfo = new WordMaskInfo();
        wordMaskInfo.maskedWord = newMask.toString();
        wordMaskInfo.guessesLeft = (short) model.getGuessesLeft(model.getUsername());
        model.updateWordMask(wordMaskInfo);

        // Update the view
        view.updateWordDisplay(model.getMaskedWord());

        System.out.println("[GameController] Updated word mask locally to: " + newMask.toString());
    }

    /**
     * Initialize a new round
     *
     * @return true if initialization was successful, false otherwise
     */
    private boolean initializeRound() {
        if (gameOver) return false;
        // Guard against double initialization
        if (isInitializingRound) {
            System.out.println("[GameController] Skipping duplicate round initialization");
            return false;
        }

        isInitializingRound = true;
        try {
            System.out.println("[GameController] Initializing round: Current round = " + model.getCurrentRound());
            fetchGameSettings();

            try {
                int serverRound = GameServiceDAO.getCurrentRoundNumber(model.getGameSessionId());
                int clientRound = model.getCurrentRound();

                if (serverRound != clientRound) {
                    System.out.println("[GameController] CRITICAL SYNC: Client round " +
                            clientRound + " -> Server round " + serverRound);
                    model.setCurrentRound(serverRound);
                    // Clear any stale prepared words since we might be jumping rounds
                    model.setNextRoundWord(null);
                    model.setNeedsNewWordForNextRound(false);
                }
            } catch (Exception e) {
                System.err.println("[GameController] Error synchronizing round numbers: " + e.getMessage());
            }

            // --- Always fetch synchronized timer info from server for every round ---
            try {
                String roundStartTimeStr = gameService.getRoundStartTime(model.getGameSessionId(), model.getCurrentRound());
                short roundDuration = gameService.getRoundDuration(model.getGameSessionId());
                if (roundStartTimeStr == null || roundStartTimeStr.isEmpty()) {
                    throw new Exception("No round start time available from server (empty or null string)");
                }
                this.roundStartTime = java.time.LocalDateTime.parse(roundStartTimeStr);
                this.roundDurationSeconds = roundDuration;
                System.out.println("[GameController] Synchronized roundStartTime: " + roundStartTime + ", duration: " + roundDurationSeconds);
            } catch (Exception e) {
                System.err.println("[GameController] Error fetching round timer info: " + e.getMessage());
                // Fallback: use local timer if needed
                this.roundStartTime = java.time.LocalDateTime.now();
                this.roundDurationSeconds = 30; // or your default
            }
            // --- End fetch synchronized timer info ---
            model.startNewRound();
            correctLetters.clear();

            // --- Reset all players' lives to MAX_GUESSES_PER_ROUND ---
            String[] players = playerRoundsWon.keySet().toArray(new String[0]);
            model.resetGuessesLeftForAll(java.util.Arrays.asList(players), MAX_GUESSES_PER_ROUND);
            // Sync UI for current player
            view.updateGuessesLeft(model.getGuessesLeft(model.getUsername()));

            // Start round sync polling for this round
            startRoundSyncPolling();

            // --- Get the word for this round ---
            String word = null;
            boolean wordFromServer = false;

            if (wordService != null) {
                try {
                    String gameId = model.getGameSessionId();
                    if (gameId == null || gameId.isEmpty()) {
                        System.err.println("[GameController] Invalid game session ID");
                        throw new Exception("Invalid game session ID");
                    }

                    // First check if the model already has a current word (from startNewRound)
                    if (model.hasCurrentWord()) {
                        word = model.getCurrentWord();
                        System.out.println("[GameController] Using word already set in model: " + word);
                        wordFromServer = true;
                    } else if (model.needsNewWordForNextRound()) {
                        // NOW is the right time to call getNewWordForNextRound
                        word = wordService.getNewWordForNextRound(gameId);
                        model.setNeedsNewWordForNextRound(false);
                        System.out.println("[GameController] Got new word for next round: " + word);
                        wordFromServer = true;
                    } else {
                        // Get the word from the server (only source)
                        try {
                            word = wordService.getRandomWord(gameId);
                            if (word != null && !word.isEmpty()) {
                                System.out.println("[GameController] Got word from server: " + word);
                                wordFromServer = true;
                            } else {
                                System.err.println("[GameController] Server returned null or empty word");
                                throw new Exception("Server returned null or empty word");
                            }
                        } catch (Exception e) {
                            System.err.println("[GameController] Error getting word from server: " + e.getMessage());
                            throw e; // Rethrow to prevent fallback to local words
                        }
                    }

                    // Store the word in the model if not already set
                    if (word != null && !word.isEmpty() && !model.hasCurrentWord()) {
                        model.setCurrentWord(word);

                        // Add to used words list to prevent duplicates
                        usedWords.add(word);
                    }

                    // Check for word repetition only when moving to a new round
                    if (word != null && !word.isEmpty() && usedWords.contains(word) && !model.hasCurrentWord()) {
                        System.err.println("[GameController] Word repetition detected for new round: " + word + ". Requesting different word.");
                        try {
                            // Try to get a different word for the new round
                            String newWord = wordService.getRandomWord(gameId);
                            if (newWord != null && !newWord.isEmpty() && !usedWords.contains(newWord)) {
                                word = newWord;
                                model.setCurrentWord(word);
                                usedWords.add(word);
                                System.out.println("[GameController] Got different word for new round to avoid repetition: " + word);
                            } else {
                                System.err.println("[GameController] Could not get different word for new round, using original: " + word);
                            }
                        } catch (Exception e) {
                            System.err.println("[GameController] Error getting different word for new round: " + e.getMessage());
                        }
                    }

                    if (word == null || word.isEmpty()) {
                        System.err.println("[GameController] WordService returned null or empty word");
                        throw new Exception("WordService returned null or empty word");
                    }

                    // Create masked word
                    StringBuilder maskedBuilder = new StringBuilder();
                    for (int i = 0; i < word.length(); i++) {
                        maskedBuilder.append("_");
                    }
                    String maskedWord = maskedBuilder.toString();
                    System.out.println("[GameController] Created mask: " + maskedWord + " for word: " + word);

                    // Update model with word mask
                    WordMaskInfo wordMaskInfo = new WordMaskInfo();
                    wordMaskInfo.maskedWord = maskedWord;
                    wordMaskInfo.guessesLeft = (short) MAX_GUESSES_PER_ROUND;
                    model.updateWordMask(wordMaskInfo);

                    // Update UI
                    try {
                        view.startRound(model.getCurrentRound(), word.length(), roundDurationSeconds);
                        view.updateWordDisplay(maskedWord);
                        view.updateGuessesLeft(model.getGuessesLeft(model.getUsername()));
                        view.updateStatus("New round started! Guess the word!");
                        return true;
                    } catch (Exception viewEx) {
                        System.err.println("[GameController] Error starting round in view: " + viewEx.getMessage());
                        if (viewEx instanceof NullPointerException) {
                            viewEx.printStackTrace();
                        }
                        throw viewEx;
                    }
                } catch (Exception e) {
                    System.err.println("[GameController] Error using WordService directly: " +
                            (e.getMessage() != null ? e.getMessage() : "null - see stack trace"));
                    e.printStackTrace();
                }
            }
            // Fallback to getting word mask if direct word fetching failed
            if (!updateWordMask()) {
                return false;
            }
            int wordLength = model.getMaskedWord().length();
            view.startRound(model.getCurrentRound(), wordLength, roundDurationSeconds);
            view.updateStatus("New round started! Guess the word!");
            return true;
        } catch (Exception e) {
            System.err.println("[GameController] Error initializing round: " + e.getMessage());
            view.updateStatus("Error initializing round: " + e.getMessage());
            return false;
        } finally {
            // Always reset initialization flag
            isInitializingRound = false;
        }
    }

    /**
     * Update the word mask from the server
     *
     * @return true if update was successful, false otherwise
     */
    private boolean updateWordMask() {
        try {
            // Get word mask from server with retries
            WordMaskInfo wordMaskInfo = getWordMaskWithRetry();

            if (wordMaskInfo == null || wordMaskInfo.maskedWord == null) {
                return handleNullWordMask();
            }

            // Process the word mask to only show letters the current player has guessed
            String processedMask = processWordMask(wordMaskInfo.maskedWord);
            wordMaskInfo.maskedWord = processedMask;

            // Update the model and view - but DON'T overwrite per-player lives with server value
            // Only update the masked word, keep the current player's lives intact
            model.updateWordMask(wordMaskInfo);
            view.updateWordDisplay(model.getMaskedWord());
            // Use the current player's actual lives from the model, not the server value
            view.updateGuessesLeft(model.getGuessesLeft(model.getUsername()));

            return true;
        } catch (GameNotFound e) {
            // Game not found on server - this is okay when we're in local mode
            // Just log it but don't show messages to the player
            System.err.println("[GameController] Game session not found on server. Using local mode.");

            // Only return to main menu if we really need to connect to the server
            if (!model.hasLocalWord()) {
                // Use a short delay before navigating
                Timer returnTimer = new Timer(1500, ev -> navigateToMainMenu());
                returnTimer.setRepeats(false);
                returnTimer.start();
            }

            return false;
        } catch (Exception e) {
            System.err.println("[GameController] Error updating word mask: " + e.getMessage());

            // Only show error if we can't continue locally
            if (!model.hasLocalWord()) {
                // Show error and offer to retry or return to menu
                view.showErrorDialog(
                        "Error",
                        "Error updating word mask: " + e.getMessage(),
                        () -> navigateToLobby()
                );
            }

            return false;
        }
    }

    /**
     * Get word mask from server with retry logic
     */
    private WordMaskInfo getWordMaskWithRetry() throws Exception {
        WordMaskInfo wordMaskInfo = null;
        int retryCount = 0;
        Exception lastException = null;

        // Try up to 3 times with a small delay between attempts
        while (retryCount < 3 && wordMaskInfo == null) {
            try {
                wordMaskInfo = gameService.getWordMask(model.getUsername());
                // If we get here, the call succeeded
                return wordMaskInfo;
            } catch (GameNotFound e) {
                lastException = e;
                retryCount++;

                System.err.println("[GameController] GameNotFound on attempt " + retryCount +
                        " of 3. Session ID: " + model.getGameSessionId());

                // Wait before retrying
                if (retryCount < 3) {
                    try {
                        Thread.sleep(500 * retryCount);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                    }
                }
            } catch (Exception e) {
                // For other exceptions, just throw immediately
                throw e;
            }
        }

        // If we get here, all retries failed with GameNotFound
        if (lastException != null) {
            throw lastException;
        }
        return null;
    }

    /**
     * Handle case when word mask is null
     */
    private boolean handleNullWordMask() {
        System.err.println("[GameController] Received null word mask from server");

        // Show error and offer to retry or return to menu
        view.showErrorDialog(
                "Error",
                "Could not retrieve word data from server. Would you like to try again?",
                () -> navigateToLobby()
        );
        return false;
    }

    /**
     * Process the word mask to only show letters the player has guessed
     */
    private String processWordMask(String originalMask) {
        StringBuffer playerSpecificMask = new StringBuffer();

        for (int i = 0; i < originalMask.length(); i++) {
            char currentChar = originalMask.charAt(i);

            // If it's an underscore, keep it as is
            if (currentChar == '_') {
                playerSpecificMask.append('_');
            }
            // If it's a letter, check if the current player has guessed it
            else {
                if (model.isLetterGuessed(currentChar)) {
                    playerSpecificMask.append(currentChar);
                } else {
                    playerSpecificMask.append('_');
                }
            }
        }
        return playerSpecificMask.toString();
    }

    /**
     * Check if the round is over
     */
    private void checkRoundStatus() {
        try {
            if (model.isWordGuessed()) {
                handleRoundWin();
            } else if (model.hasLostRound()) {
                handleRoundLoss();
            }
        } catch (Exception e) {
            // If an exception occurs during round status check, log and return to main menu
            System.err.println("[GameController] Error checking round status: " + e.getMessage());

            view.updateStatus("Error checking game status. Returning to main menu...");

            // Use a short delay before navigating
            Timer returnTimer = new Timer(1500, ev -> navigateToMainMenu());
            returnTimer.setRepeats(false);
            returnTimer.start();
        }
    }

    /**
     * Handle round win
     */
    private void handleRoundWin() {
        stopRoundSyncPolling();
        String word = getActualWord();
        model.endRound(true);

        try {
            GameServiceDAO.markRoundGuessed(model.getGameSessionId(), model.getCurrentRound() - 1, model.getUsername());
            int serverRound = GameServiceDAO.getCurrentRoundNumber(model.getGameSessionId());
            int clientRound = model.getCurrentRound();
            if (serverRound <= clientRound) {
                GameServiceDAO.incrementGameRound(model.getGameSessionId());
                GameServiceDAO.forceRoundCompletionForAllPlayers(model.getGameSessionId(), clientRound);
                model.setCurrentRound(clientRound + 1);
            } else {
                model.setCurrentRound(serverRound);
            }
        } catch (Exception e) {
            System.err.println("[GameController] Error updating database after round win: " + e.getMessage());
        }

        updateAllPlayerScoresFromDB();
        int wins = playerRoundsWon.getOrDefault(model.getUsername(), 0);
        System.out.println("[GameController] Round won - Round ended");
        System.out.println("[GameController] Current round word was: " + word);

        if (wordService != null && word != null && !word.isEmpty()) {
            try {
                usedWords.add(word);
                System.out.println("[GameController] Word tracked locally as used: " + word);
            } catch (Exception e) {
                System.err.println("[GameController] Error tracking used word: " + e.getMessage());
            }
        }

        view.updateStatus("You guessed the word! Round won! The word was: " + word +
                " (Total round wins: " + wins + ")");

        if (wins >= 3) {
            endGameWithWinner(model.getUsername());
        } else {
            System.out.println("[GameController] Winner polling for next round");
            pollForNextRound();
        }
    }

    /**
     * Handle round loss
     */
    private void handleRoundLoss() {
        // Immediately check if the game is finished and show Game Over if so
        if (isGameFinishedAndShowPopupIfNeeded()) {
            return;
        }
        stopRoundSyncPolling();
        String word = getActualWord();
        model.endRound(false);

        System.out.println("[GameController] Round lost - Round ended");
        System.out.println("[GameController] Current round word was: " + word);
        if (wordService != null && word != null && !word.isEmpty()) {
            try {
                usedWords.add(word);
                System.out.println("[GameController] Word tracked locally as used: " + word);
            } catch (Exception e) {
                System.err.println("[GameController] Error tracking used word: " + e.getMessage());
            }
        }
        view.updateStatus("Round lost! Out of guesses or time. The word was: " + word);
        updateAllPlayerScoresFromDB();
        String winner = getFirstToThreeWinner();
        if (winner != null) {
            endGameWithWinner(winner);
        } else if (model.isRoundTimedOut()) {
            // Only transition if the round timed out for everyone
            System.out.println("[GameController] Loser polling for next round (timer expired)");
            // --- BEGIN: WIN LOGIC MIRROR (without markRoundGuessed) ---
            try {
                int serverRound = GameServiceDAO.getCurrentRoundNumber(model.getGameSessionId());
                int clientRound = model.getCurrentRound();
                if (serverRound <= clientRound) {
                    // CRITICAL: Update the currentRound in the gameservice table to stay in sync
                    GameServiceDAO.incrementGameRound(model.getGameSessionId());
                    System.out.println("[GameController] Incremented round number in gameservice table for ALL players (loss)");

                    // NEW: Force round completion for ALL players in this session
                    GameServiceDAO.forceRoundCompletionForAllPlayers(model.getGameSessionId(), clientRound);
                    System.out.println("[GameController] Forced round completion for all players in session (loss)");

                    // Now increment the client-side round number to match
                    model.setCurrentRound(clientRound + 1);
                    System.out.println("[GameController] Current round after increment (loss): " + model.getCurrentRound());
                } else {
                    System.out.println("[GameController] Server round already incremented, skipping increment (loss)");
                    // Sync client round with server round
                    model.setCurrentRound(serverRound);
                    System.out.println("[GameController] Synchronized client round with server (loss): " + model.getCurrentRound());
                }
            } catch (Exception e) {
                System.err.println("[GameController] Error updating database after round loss: " + e.getMessage());
            }
            // --- END: WIN LOGIC MIRROR ---
            pollForNextRound();
        } else {
            // Player is out of guesses, but round is still ongoing for others
            view.disableKeyboard();
            view.updateStatus("You are out of guesses! Waiting for other players to finish...");
            // Show popup that player is out of guesses and must wait
            view.showOutOfGuessesDialog(() -> {
                // This callback is called when the dialog is closed
                // The player should continue waiting for the round to end
                view.updateStatus("You are out of guesses! Waiting for other players to finish...");
            });
            // CRITICAL: Start polling for round completion instead of immediately transitioning
            // This ensures the player waits for the server to actually end the round
            System.out.println("[GameController] Player out of guesses - starting round completion polling");
            pollForNextRound();
        }
    }

    /**
     * Show transition between rounds
     */
    private void showRoundTransition(boolean won, String actualWord, Runnable onTransitionComplete) {
        if (gameOver) {
            if (view != null) view.hideOverlayPanel();
            return;
        }
        try {
            GameManagerService gameManagerService = PlayerCORBA.getInstance().getGameManagerService();
            GameSession[] sessions = gameManagerService.listActiveGameSessions();
            for (GameSession session : sessions) {
                if (session.gameId.equals(model.getGameSessionId()) && "FINISHED".equals(session.sessionStatus)) {
                    String winnerUsername = null;
                    try {
                        winnerUsername = Server_Java.dbobj.GameServiceDAO.getWinnerUsername(model.getGameSessionId());
                    } catch (Exception ex) {
                        System.err.println("[GameController] Error fetching winner username in showRoundTransition: " + ex.getMessage());
                    }
                    if (winnerUsername == null || winnerUsername.isEmpty()) {
                        updateAllPlayerScoresFromDB();
                        winnerUsername = getFirstToThreeWinner();
                    }
                    if (!model.getUsername().equals(winnerUsername)) {
                        endGameWithWinner(winnerUsername);
                    }
                    return;
                }
            }
        } catch (Exception e) {
            System.err.println("[GameController] Error checking game finished in showRoundTransition: " + e.getMessage());
        }
        // Disable keyboard during the transition
        stopRoundSyncPolling();
        if (gameTimer != null) {
            gameTimer.stop();
            System.out.println("[GameController] Stopped main round timer for intermission.");
        }
        view.disableKeyboard();
        if (actualWord != null && !actualWord.isEmpty()) {
            usedWords.add(actualWord);
            System.out.println("[GameController] Added word to used list: " + actualWord);
        }
        System.out.println("[GameController] Before round transition, currentRound = " + model.getCurrentRound());
        view.showRoundResults(won, actualWord, () -> {
            if (gameOver) {
                if (view != null) view.hideOverlayPanel();
                return;
            }
            // Do NOT reset the timer locally here. The next round's timer will be fetched from the server in initializeRound.
            if (onTransitionComplete != null) {
                onTransitionComplete.run();
            }
        });
    }

    /**
     * Get the actual word for the current round
     */
    private String getActualWord() {
        try {
            // First try to get it from the model's current word
            if (model.hasCurrentWord()) {
                String modelWord = model.getCurrentWord();
                System.out.println("[GameController] getActualWord - Using current word from model: " + modelWord);
                return modelWord;
            }

            // Try to get directly from wordService as a backup
            if (wordService != null) {
                try {
                    String gameId = model.getGameSessionId();
                    // Use direct call to avoid any potential side effects that might return the next word
                    String serviceWord = wordService.getRandomWord(gameId);
                    if (serviceWord != null && !serviceWord.isEmpty()) {
                        System.out.println("[GameController] getActualWord - Got from WordService: " + serviceWord);
                        return serviceWord;
                    }
                } catch (Exception e) {
                    // Log but continue to next method
                    System.err.println("[GameController] Error getting word from WordService: " + e.getMessage());
                }
            }

            // If all else fails, return masked word
            String maskedWord = model.getMaskedWord();
            if (maskedWord == null || maskedWord.isEmpty()) {
                return "Unknown word";
            }
            return maskedWord + " (partially revealed)";
        } catch (Exception e) {
            System.err.println("[GameController] Error getting actual word: " + e.getMessage());
            return "Unknown word";
        }
    }

    /**
     * Start the game timer
     */
    private void startGameTimer() {
        // Check if model is initialized
        if (model == null) {
            System.err.println("[GameController] Cannot start game timer - model is null");
            return;
        }

        final int[] tickCounter = {0};

        gameTimer = new Timer(1000, e -> {
            if (model != null && model.isRoundActive()) {
                try {
                    // Update time remaining using synchronized timer
                    int timeLeft = getSynchronizedTimeLeft();
                    view.updateTimeLeft(timeLeft);

                    // Update player info periodically
                    tickCounter[0]++;
                    if (tickCounter[0] >= 5) { // every 5 seconds
                        updatePlayerInfo();
                        tickCounter[0] = 0;
                    }

                    // Check if time is up
                    if (timeLeft <= 0) {
                        handleTimeUp();
                    }
                } catch (Exception timerEx) {
                    System.err.println("[GameController] Error in game timer: " + timerEx.getMessage());
                }
            }
        });

        gameTimer.start();
    }

    // Helper to get synchronized time left for the round
    private int getSynchronizedTimeLeft() {
        if (roundStartTime == null) return roundDurationSeconds;
        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        long elapsed = java.time.Duration.between(roundStartTime, now).getSeconds();
        int remaining = roundDurationSeconds - (int) elapsed;
        return Math.max(0, remaining);
    }

    /**
     * Handle time up for a round
     */
    private void handleTimeUp() {
        // Check if the game is already finished (another player won)
        try {
            GameManagerService gameManagerService = PlayerCORBA.getInstance().getGameManagerService();
            GameSession[] sessions = gameManagerService.listActiveGameSessions();
            for (GameSession session : sessions) {
                if (session.gameId.equals(model.getGameSessionId()) && "FINISHED".equals(session.sessionStatus)) {
                    // Game is finished, show game over dialog for loser
                    String winnerUsername = null;
                    try {
                        winnerUsername = Server_Java.dbobj.GameServiceDAO.getWinnerUsername(model.getGameSessionId());
                    } catch (Exception ex) {
                        System.err.println("[GameController] Error fetching winner username in handleTimeUp: " + ex.getMessage());
                    }
                    if (winnerUsername == null || winnerUsername.isEmpty()) {
                        updateAllPlayerScoresFromDB();
                        winnerUsername = getFirstToThreeWinner();
                    }
                    endGameWithWinner(winnerUsername);
                    return;
                }
            }
        } catch (Exception e) {
            System.err.println("[GameController] Error checking game finished in handleTimeUp: " + e.getMessage());
        }
        handleRoundLoss();
    }

    /**
     * Update player information and scores
     */
    private void updatePlayerInfo() {
        try {
            // Get updated player list
            String[] players = getPlayersInSession(model.getGameSessionId());

            if (players != null && players.length > 0) {
                for (String player : players) {
                    // Initialize round wins if not already present
                    if (!playerRoundsWon.containsKey(player)) {
                        playerRoundsWon.put(player, 0);
                    }
                }
            }
            // Also check for updated game settings
            fetchGameSettings();
        } catch (Exception e) {
            System.err.println("[GameController] Error updating player info: " + e.getMessage());
        }
    }

    /**
     * Fetch game settings from the server and apply them
     */
    private void fetchGameSettings() {
        try {
            // Get round duration directly from AdminServiceDAO
            short roundDuration = AdminServiceDAO.getRoundTime();

            // Update the model with the round duration
            if (roundDuration > 0) {
                model.setRoundDurationSeconds(roundDuration);
                System.out.println("[GameController] Updated round duration: " + roundDuration + " seconds");
            }

            // Additional settings can be fetched here if needed

        } catch (Exception e) {
            // Ignore exceptions to prevent disrupting normal gameplay
            System.err.println("[GameController] Error in fetchGameSettings: " + e.getMessage());
        }
    }

    /**
     * Get the final word to display.
     */
    private String getFinalWord() {
        try {
            // Try to get directly from wordService first
            if (wordService != null) {
                try {
                    String gameId = model.getGameSessionId();
                    String finalWord = wordService.getRandomWord(gameId);
                    if (finalWord != null && !finalWord.isEmpty()) {
                        System.out.println("[GameController] getFinalWord - Got from WordService: " + finalWord);
                        return finalWord;
                    }
                } catch (Exception e) {
                    System.err.println("[GameController] Error getting final word from WordService: " + e.getMessage());
                }
            }

            // Then try to get from word mask
            try {
                WordMaskInfo wordMaskInfo = gameService.getWordMask(model.getUsername());
                if (wordMaskInfo != null && wordMaskInfo.maskedWord != null) {
                    System.out.println("[GameController] getFinalWord - Got from word mask: " + wordMaskInfo.maskedWord);
                    return wordMaskInfo.maskedWord;
                }
            } catch (GameNotFound gnf) {
                // Game not found on server, silently continue to fallback
            } catch (Exception e) {
                System.err.println("[GameController] Error getting word mask for final word: " + e.getMessage());
            }

            // Fallback to the current word in the model
            if (model.hasCurrentWord()) {
                return model.getCurrentWord();
            }
        } catch (Exception e) {
            System.err.println("[GameController] Error getting final word: " + e.getMessage());
        }

        // Last resort fallback to the current masked word
        String maskedWord = model.getMaskedWord();
        if (maskedWord == null || maskedWord.isEmpty()) {
            return "Unknown word";
        }
        return maskedWord;
    }

    /**
     * Navigate to the lobby
     */
    private void navigateToLobby() {
        cleanup();

        SwingUtilities.invokeLater(() -> {
            try {
                LobbyController lobbyController = new LobbyController(model.getUsername());
                lobbyController.showLobbyView();
            } catch (Exception e) {
                navigateToMainMenu();
            }
        });
    }

    /**
     * Navigate to the main menu
     */
    private void navigateToMainMenu() {
        cleanup();

        SwingUtilities.invokeLater(() -> {
            UserMainController mainController = new UserMainController(model.getUsername());
            mainController.showMainView();
        });
    }

    /**
     * Clean up resources
     */
    private void cleanup() {
        // Stop timers
        if (gameTimer != null) {
            gameTimer.stop();
        }
        if (initRetryTimer != null) {
            initRetryTimer.stop();
        }
        // Stop the game finished polling timer
        stopGameFinishedSyncPolling();
        // Dispose of view
        if (view != null) {
            view.dispose();
        }
    }

    /**
     * Show the game view
     */
    public void showGameView() {
        startGame();
    }

    /**
     * Check if the game exists on the server
     *
     * @return true if the game exists, false otherwise
     */
    private boolean checkGameExistsOnServer() {
        try {
            WordMaskInfo wordMaskInfo = gameService.getWordMask(model.getUsername());
            return wordMaskInfo != null && wordMaskInfo.maskedWord != null;
        } catch (GameNotFound gnf) {
            // Game not found, silently return false
            return false;
        } catch (Exception e) {
            System.err.println("[GameController] Error checking if game exists: " + e.getMessage());
            return false; // Assume game doesn't exist if we can't check
        }
    }

    /**
     * Prepare a new word for the next round
     */
    private String prepareWordForNextRound() {
        String gameId = model.getGameSessionId();
        if (wordService == null || gameId == null || gameId.isEmpty()) {
            System.err.println("[GameController] Cannot prepare word for next round: " +
                    (wordService == null ? "WordService is null" : "Invalid game ID"));
            return null;
        }

        try {
            // Sleep briefly to allow server to complete any pending operations
            try {
                Thread.sleep(100);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }

            // IMPORTANT: Don't call getNewWordForNextRound during intermission
            // Instead, store a flag to indicate we need to get a new word when the round actually starts
            model.setNeedsNewWordForNextRound(true);
            System.out.println("[GameController] Marked model to get new word at round start");

            return "WORD_WILL_BE_FETCHED_AT_ROUND_START";
        } catch (Exception e) {
            System.err.println("[GameController] Error preparing word for next round: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Show the final game results for first to 3 round wins
     */
    private void endGameWithWinner(String winnerUsername) {
        // COMPREHENSIVE DEBUGGING - Add this to identify the exact issue
        System.out.println("[GameController] endGameWithWinner called with winner: " + winnerUsername);
        System.out.println("[GameController] gameOver flag: " + gameOver);
        System.out.println("[GameController] view is null: " + (view == null));
        System.out.println("[GameController] Current thread: " + Thread.currentThread().getName());

        if (view != null) {
            System.out.println("[GameController] view.frame is null: " + (view.frame == null));
            System.out.println("[GameController] view.frame.isDisplayable(): " + (view.frame != null ? view.frame.isDisplayable() : "N/A"));

            PlayerScoresPanel panel = view.getPlayerScoresPanel();
            System.out.println("[GameController] PlayerScoresPanel is null: " + (panel == null));
        }

        // FIX: Handle null winner username
        if (winnerUsername == null || winnerUsername.trim().isEmpty()) {
            System.err.println("[GameController] Winner username is null or empty, attempting to determine winner...");
            try {
                updateAllPlayerScoresFromDB();
                winnerUsername = getFirstToThreeWinner();
                if (winnerUsername == null || winnerUsername.trim().isEmpty()) {
                    winnerUsername = "Unknown Player";
                    System.err.println("[GameController] Could not determine winner, using fallback");
                } else {
                    System.out.println("[GameController] Determined winner as: " + winnerUsername);
                }
            } catch (Exception e) {
                System.err.println("[GameController] Error determining winner: " + e.getMessage());
                winnerUsername = "Unknown Player";
            }
        }

        if (gameOver) return;
        gameOver = true;

        // Stop all timers and polling
        if (gameTimer != null) {
            gameTimer.stop();
            gameTimer = null;
        }
        if (initRetryTimer != null) {
            initRetryTimer.stop();
            initRetryTimer = null;
        }
        if (roundSyncTimer != null) {
            roundSyncTimer.stop();
            roundSyncTimer = null;
        }
        stopGameFinishedSyncPolling();

        if (view != null) view.hideOverlayPanel();

        // Set winner status
        model.setWinner(winnerUsername.equals(model.getUsername()));

        // Set game as finished in DB
        try {
            GameServiceDAO.setGameFinished(model.getGameSessionId(), winnerUsername);
        } catch (Exception e) {
            System.err.println("[GameController] Error setting game finished: " + e.getMessage());
        }

        // Log game result
        System.out.println("[GameController] Game ended. Winner: " + winnerUsername);

        // Update status message and show dialog based on whether current player is winner
        String statusMessage;
        if (winnerUsername.equals(model.getUsername())) {
            statusMessage = "Game completed! You are the winner (first to 3 round wins)!";
            if (view != null) {
                view.showGameOverDialog(true);
                // Add listener for dialog close
                view.addGameOverDialogListener(() -> {
                    if (view != null) view.setVisible(false);
                    navigateToMainMenu();
                });
            }
        } else {
            statusMessage = "Game completed! Winner: " + winnerUsername + " (first to 3 round wins)";
            boolean dialogShown = false;

            // Enhanced dialog showing with multiple fallbacks
            if (view != null && view.frame != null && view.frame.isDisplayable()) {
                try {
                    SwingUtilities.invokeLater(() -> {
                        try {
                            view.showGameOverDialog(false);
                            // Add listener for dialog close
                            view.addGameOverDialogListener(() -> {
                                if (view != null) view.setVisible(false);
                                navigateToMainMenu();
                            });
                            System.out.println("[GameController] Successfully showed game over dialog via view");
                        } catch (Exception ex) {
                            System.err.println("[GameController] Error showing view dialog: " + ex.getMessage());
                            // Show fallback dialog
                            showFallbackDialog();
                        }
                    });
                    dialogShown = true;
                } catch (Exception ex) {
                    System.err.println("[GameController] Error scheduling view dialog: " + ex.getMessage());
                }
            }

            if (!dialogShown) {
                showFallbackDialog();
            }
        }

        if (view != null) view.updateStatus(statusMessage);

        // FIX: Highlight the winner in the PlayerScoresPanel with bulletproof null checks
        try {
            if (view != null && view.frame != null && view.frame.isDisplayable()) {
                PlayerScoresPanel playerScoresPanel = view.getPlayerScoresPanel();
                if (playerScoresPanel != null) {
                    // Ensure this runs on EDT
                    String finalWinnerUsername = winnerUsername;
                    SwingUtilities.invokeLater(() -> {
                        try {
                            playerScoresPanel.highlightPlayer(finalWinnerUsername);
                            System.out.println("[GameController] Successfully highlighted winner: " + finalWinnerUsername);
                        } catch (Exception e) {
                            System.err.println("[GameController] Error in highlight player EDT task: " + e.getMessage());
                        }
                    });
                } else {
                    System.out.println("[GameController] PlayerScoresPanel is null, cannot highlight winner");
                }
            } else {
                System.out.println("[GameController] View or frame is null/not displayable, cannot highlight winner");
            }
        } catch (Exception ex) {
            System.err.println("[GameController] Error highlighting winner in PlayerScoresPanel: " + ex.getMessage());
            ex.printStackTrace();
        }

        // Update leaderboard
        try {
            if (!leaderboardWinUpdated && winnerUsername.equals(model.getUsername())) {
                // Only the winner's client updates the leaderboard
                Client_Java.player.controller.LeaderboardsController leaderboardController = new Client_Java.player.controller.LeaderboardsController();
                leaderboardController.updatePlayerWins(winnerUsername);
                leaderboardWinUpdated = true;
            }
        } catch (Exception e) {
            System.err.println("[GameController] Error updating leaderboard wins via LeaderboardsController: " + e.getMessage());
        }
    }

    /**
     * Show fallback dialog when main view is not available
     */
    private void showFallbackDialog() {
        SwingUtilities.invokeLater(() -> {
            try {
                javax.swing.JOptionPane.showMessageDialog(null,
                        "Game Over! Another player has won the game!",
                        "Game Over",
                        javax.swing.JOptionPane.INFORMATION_MESSAGE);
                System.out.println("[GameController] Successfully showed fallback dialog");
                // Navigate to main menu after fallback dialog
                if (view != null) view.setVisible(false);
                navigateToMainMenu();
            } catch (Exception ex) {
                System.err.println("[GameController] Error showing fallback Game Over dialog: " + ex.getMessage());
            }
        });
    }

    /**
     * Check for a winner (first to 3 round wins)
     */
    private String getFirstToThreeWinner() {
        for (Map.Entry<String, Integer> entry : playerRoundsWon.entrySet()) {
            if (entry.getValue() >= 3) {
                return entry.getKey();
            }
        }
        return null;
    }

    // Helper to update all player scores from DB and update the PlayerScoresPanel
    private void updateAllPlayerScoresFromDB() {
        String[] players = playerRoundsWon.keySet().toArray(new String[0]);
        for (String player : players) {
            int wins = 0;
            try {
                wins = GameServiceDAO.getPlayerRoundWins(model.getGameSessionId(), player);
            } catch (Exception e) {
                System.err.println("[GameController] Error fetching round wins for " + player + ": " + e.getMessage());
            }
            playerRoundsWon.put(player, wins);
            view.getPlayerScoresPanel().updateScore(player, wins);
        }
    }

    /**
     * Poll for round completion and transition to next round
     */
    private void pollForNextRound() {
        // The completed round is the one we just finished (current - 1)
        final int completedRound = model.getCurrentRound() - 1;

        System.out.println("[GameController] Started polling for completion of round " + completedRound);

        // ENHANCED: More frequent server synchronization checks
        try {
            int serverRound = GameServiceDAO.getCurrentRoundNumber(model.getGameSessionId());
            System.out.println("[GameController] Polling for next round. Server round: " + serverRound + ", Client round: " + model.getCurrentRound());
            
            // CRITICAL: Only sync if server is ahead AND round is actually complete
            if (serverRound > model.getCurrentRound()) {
                // Check if the round is actually complete before transitioning
                boolean roundComplete = GameServiceDAO.isRoundComplete(model.getGameSessionId(), completedRound);
                if (roundComplete) {
                    System.out.println("[GameController] Server is ahead and round is complete - syncing client to server round " + serverRound);
                    model.setCurrentRound(serverRound);
                    showRoundTransition(false, getActualWord(), this::initializeRound);
                    return;
                } else {
                    System.out.println("[GameController] Server is ahead but round not complete - waiting for round to finish");
                }
            }
        } catch (Exception e) {
            System.err.println("[GameController] Error checking server round number: " + e.getMessage());
        }

        // Reduced fallback timeout since we have better sync logic
        Timer fallbackTimer = new Timer(15000, e -> {
            System.out.println("[GameController] Fallback timer triggered - forcing round transition");
            try {
                // Force sync with server before transition
                int serverRound = GameServiceDAO.getCurrentRoundNumber(model.getGameSessionId());
                if (serverRound != model.getCurrentRound()) {
                    model.setCurrentRound(serverRound);
                    System.out.println("[GameController] Fallback sync: Updated client round to " + serverRound);
                }
            } catch (Exception ex) {
                System.err.println("[GameController] Error in fallback sync: " + ex.getMessage());
            }
            showRoundTransition(false, getActualWord(), this::initializeRound);
        });
        fallbackTimer.setRepeats(false);
        fallbackTimer.start();

        // More frequent polling for better responsiveness
        Timer pollTimer = new Timer(500, null); // Reduced from 1000ms to 500ms
        pollTimer.addActionListener(e -> {
            try {
                // Check both round completion AND server round number
                boolean roundComplete = GameServiceDAO.isRoundComplete(model.getGameSessionId(), completedRound);
                int currentServerRound = GameServiceDAO.getCurrentRoundNumber(model.getGameSessionId());

                System.out.println("[GameController] Polling - Round " + completedRound +
                        " complete: " + roundComplete +
                        ", Server round: " + currentServerRound +
                        ", Client round: " + model.getCurrentRound());

                // CRITICAL: Only transition if round is actually complete
                if (roundComplete) {
                    pollTimer.stop();
                    fallbackTimer.stop();

                    // Sync client round with server if needed
                    if (currentServerRound != model.getCurrentRound()) {
                        System.out.println("[GameController] Syncing client round " +
                                model.getCurrentRound() + " to server round " + currentServerRound);
                        model.setCurrentRound(currentServerRound);
                    }

                    System.out.println("[GameController] Round " + completedRound +
                            " complete, showing intermission");

                    boolean playerWon = model.isWordGuessed();
                    prepareWordForNextRound();
                    showRoundTransition(playerWon, getActualWord(), this::initializeRound);
                }

            } catch (Exception ex) {
                System.err.println("[GameController] Error polling for round completion: " + ex.getMessage());
            }
        });
        pollTimer.setRepeats(true);
        pollTimer.start();
    }

    // Call this at the start of each round
    private void startRoundSyncPolling() {
        if (roundSyncTimer != null) {
            roundSyncTimer.stop();
        }
        roundSyncTimer = new Timer(1000, e -> {
            try {
                int serverRound = GameServiceDAO.getCurrentRoundNumber(model.getGameSessionId());
                if (serverRound > model.getCurrentRound()) {
                    // CRITICAL: Only transition if the round is actually complete
                    boolean roundComplete = GameServiceDAO.isRoundComplete(model.getGameSessionId(), model.getCurrentRound() - 1);
                    if (roundComplete) {
                        System.out.println("[GameController] Detected server round advance and round completion! Forcing transition.");
                        // End the round for this client and transition
                        model.setCurrentRound(serverRound);
                        stopRoundSyncPolling();
                        showRoundTransition(false, getActualWord(), this::initializeRound);
                    } else {
                        System.out.println("[GameController] Server round advanced but round not complete - waiting for round to finish");
                    }
                }
            } catch (Exception ex) {
                System.err.println("[GameController] Error in round sync polling: " + ex.getMessage());
            }
        });
        roundSyncTimer.setRepeats(true);
        roundSyncTimer.start();
        System.out.println("[GameController] Started round sync polling.");
    }

    private void stopRoundSyncPolling() {
        if (roundSyncTimer != null) {
            roundSyncTimer.stop();
            roundSyncTimer = null;
            System.out.println("[GameController] Stopped round sync polling.");
        }
    }

    // Add polling for game finished state
    private void startGameFinishedSyncPolling() {
        if (gameFinishedSyncTimer != null) {
            gameFinishedSyncTimer.stop();
        }
        gameFinishedSyncTimer = new Timer(1000, e -> {
            if (gameOver) return;
            try {
                if (gameService == null) return;
                String status = gameService.getGameStatus(model.getUsername());
                switch (status) {
                    case "WON":
                        // If we aren't already marked winner locally...
                        if (!model.isWinner()) {
                            model.setWinner(true);
                            stopGameFinishedSyncPolling();
                            endGameWithWinner(model.getUsername());
                        }
                        break;

                    case "LOST":
                        stopGameFinishedSyncPolling();
                        // Lookup who actually won
                        String winner = null;
                        try {
                            winner = Server_Java.dbobj.GameServiceDAO.getWinnerUsername(model.getGameSessionId());
                            System.out.println("[GameController] Winner from DB: " + winner);
                        } catch (Exception ex) {
                            System.err.println("[GameController] Error fetching winner from DB: " + ex.getMessage());
                        }

                        // FIX: Always ensure winner is not null before calling endGameWithWinner
                        if (winner == null || winner.trim().isEmpty()) {
                            System.out.println("[GameController] Winner is null/empty, trying fallback methods...");
                            try {
                                updateAllPlayerScoresFromDB();
                                winner = getFirstToThreeWinner();
                                System.out.println("[GameController] Fallback winner: " + winner);
                            } catch (Exception fallbackEx) {
                                System.err.println("[GameController] Error in fallback winner detection: " + fallbackEx.getMessage());
                            }

                            // Last resort - if still null, use a placeholder
                            if (winner == null || winner.trim().isEmpty()) {
                                winner = "Unknown Player";
                                System.err.println("[GameController] Using 'Unknown Player' as winner fallback");
                            }
                        }

                        // Now winner is guaranteed to be non-null
                        endGameWithWinner(winner);
                        break;

                    default:
                        // STILL IN_PROGRESS → do nothing
                        break;
                }
            } catch (service.GameNotFound gnf) {
                // Session vanished unexpectedly → treat as finished
                stopGameFinishedSyncPolling();
                String fallbackWinner = null;
                try {
                    fallbackWinner = getFirstToThreeWinner();
                } catch (Exception ex) {
                    System.err.println("[GameController] Error getting fallback winner: " + ex.getMessage());
                }

                if (fallbackWinner == null || fallbackWinner.trim().isEmpty()) {
                    fallbackWinner = "Unknown Player";
                }

                endGameWithWinner(fallbackWinner);
            } catch (Exception ex) {
                System.err.println("[GameController] Error in game-finished polling: " + ex);
            }
        });
        gameFinishedSyncTimer.setRepeats(true);
        gameFinishedSyncTimer.start();
        System.out.println("[GameController] Started game-finished status polling.");
    }

    private void stopGameFinishedSyncPolling() {
        if (gameFinishedSyncTimer != null) {
            gameFinishedSyncTimer.stop();
            gameFinishedSyncTimer = null;
            System.out.println("[GameController] Stopped game-finished status polling.");
        }
    }

    private boolean isGameFinishedAndShowPopupIfNeeded() {
        try {
            GameManagerService gameManagerService = PlayerCORBA.getInstance().getGameManagerService();
            if (gameManagerService == null) return false;
            GameSession[] sessions = gameManagerService.listActiveGameSessions();
            for (GameSession session : sessions) {
                if (session.gameId.equals(model.getGameSessionId()) && "FINISHED".equals(session.sessionStatus)) {
                    // If this player is not the winner, show lose dialog immediately
                    if (!model.isWinner()) {
                        String winnerUsername = null;
                        try {
                            winnerUsername = Server_Java.dbobj.GameServiceDAO.getWinnerUsername(model.getGameSessionId());
                            System.out.println("[GameController] Winner from DB in popup check: " + winnerUsername);
                        } catch (Exception ex) {
                            System.err.println("[GameController] Error fetching winner username in isGameFinishedAndShowPopupIfNeeded: " + ex.getMessage());
                        }

                        // FIX: Ensure winner is not null
                        if (winnerUsername == null || winnerUsername.trim().isEmpty()) {
                            try {
                                updateAllPlayerScoresFromDB();
                                winnerUsername = getFirstToThreeWinner();
                                System.out.println("[GameController] Fallback winner in popup check: " + winnerUsername);
                            } catch (Exception fallbackEx) {
                                System.err.println("[GameController] Error in fallback winner detection: " + fallbackEx.getMessage());
                            }

                            if (winnerUsername == null || winnerUsername.trim().isEmpty()) {
                                winnerUsername = "Unknown Player";
                                System.err.println("[GameController] Using 'Unknown Player' in popup check");
                            }
                        }

                        endGameWithWinner(winnerUsername);
                        return true;
                    }
                }
            }
        } catch (Exception ex) {
            System.err.println("[GameController] Error in isGameFinishedAndShowPopupIfNeeded: " + ex.getMessage());
        }
        return false;
    }
}