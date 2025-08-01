package Client_Java.player.model;

import service.WordMaskInfo;

import java.util.HashSet;
import java.util.Set;
import java.util.Map;
import java.util.HashMap;

/**
 * GameModel - Stores data related to the game state
 * Handles word guessing, round management, and player interactions
 */
public class GameModel {
    // Constants
    private static final int ROUNDS_TO_WIN = 3;

    // Configurable settings (can be changed during gameplay)
    private int roundDurationSeconds = 30; // Default 30 seconds, but can be changed

    // Game state
    private String username;
    private String gameSessionId;
    private int currentRound = 1;
    private String maskedWord;
    private String currentWord;
    private String nextRoundWord; // Word prepared for the next round
    private Map<String, Integer> playerGuessesLeft = new HashMap<>();
    private boolean roundActive = false;
    private Set<Character> guessedLetters = new HashSet<>();

    // Round statistics
    private int roundsWon = 0;
    private long roundStartTime;
    private boolean isWinner = false;
    private boolean needsNewWordForNextRound = false;

    /**
     * Constructor initializes the game model with player information
     */
    public GameModel(String username, String gameSessionId) {
        this.username = username;
        this.gameSessionId = gameSessionId;
    }

    /**
     * Update the game state with the current word mask information
     */
    public void updateWordMask(WordMaskInfo wordMaskInfo) {
        this.maskedWord = wordMaskInfo.maskedWord;
        // DO NOT overwrite per-player lives with server value
        // The server's guessesLeft is not per-player, so we ignore it
        // Only update the masked word, keep current player's lives intact
    }

    /**
     * Set the current word for this round
     */
    public void setCurrentWord(String word) {
        this.currentWord = word;
    }

    /**
     * Get the current word for this round
     */
    public String getCurrentWord() {
        return currentWord;
    }

    /**
     * Check if the current word is set
     */
    public boolean hasCurrentWord() {
        return currentWord != null && !currentWord.isEmpty();
    }

    /**
     * Set the word prepared for the next round
     */
    public void setNextRoundWord(String word) {
        this.nextRoundWord = word;
    }

    /**
     * Get the word prepared for the next round
     */
    public String getNextRoundWord() {
        return nextRoundWord;
    }

    /**
     * Check if a word for the next round has been set
     */
    public boolean hasNextRoundWord() {
        return nextRoundWord != null && !nextRoundWord.isEmpty();
    }

    /**
     * Start a new round
     */
    public void startNewRound() {
        System.out.println("[GameModel] Starting round " + currentRound);
        roundActive = true;
        roundStartTime = System.currentTimeMillis();
        guessedLetters.clear();

        // If we have a word prepared for this round, use it
        if (nextRoundWord != null && !nextRoundWord.isEmpty()) {
            System.out.println("[GameModel] Using prepared word for round " + currentRound + ": " + nextRoundWord);
            currentWord = nextRoundWord;
            nextRoundWord = null; // Clear it after use
            System.out.println("[GameModel] Current word is now set to: " + currentWord);
        } else {
            System.out.println("[GameModel] No prepared word available for round " + currentRound);
            currentWord = null;
        }
    }

    /**
     * End the current round
     */
    public void endRound(boolean won) {
        System.out.println("[GameModel] Ending round " + currentRound + ", won: " + won);
        roundActive = false;
        if (won) {
            roundsWon++;
        }
        currentWord = null;
    }

    /**
     * Check if the player has won the game (3 rounds)
     */
    public boolean hasWonGame() {
        return roundsWon >= ROUNDS_TO_WIN;
    }

    /**
     * Record a letter guess
     */
    public void recordGuess(char letter) {
        guessedLetters.add(Character.toUpperCase(letter));
    }

    /**
     * Remove a letter from guessed letters (for invalid guesses)
     */
    public void removeGuess(char letter) {
        guessedLetters.remove(Character.toUpperCase(letter));
    }

    /**
     * Check if a letter has already been guessed
     */
    public boolean isLetterGuessed(char letter) {
        return guessedLetters.contains(letter);
    }

    /**
     * Get the remaining time in the current round (in seconds)
     */
    public int getRemainingTime() {
        if (!roundActive) {
            return 0;
        }

        long elapsedTime = System.currentTimeMillis() - roundStartTime;
        int remainingTime = roundDurationSeconds - (int) (elapsedTime / 1000);
        return Math.max(0, remainingTime);
    }

    /**
     * Check if the round has timed out
     */
    public boolean isRoundTimedOut() {
        return getRemainingTime() <= 0;
    }

    /**
     * Check if the word has been completely guessed
     */
    public boolean isWordGuessed() {
        return maskedWord != null && !maskedWord.contains("_");
    }

    /**
     * Check if the player has lost the round (no more guesses)
     */
    public boolean hasLostRound() {
        return getGuessesLeft(username) <= 0 || isRoundTimedOut();
    }

    public boolean hasLocalWord() {
        return maskedWord != null && !maskedWord.isEmpty();
    }

    // Getters and setters
    public String getUsername() {
        return username;
    }

    public String getGameSessionId() {
        return gameSessionId;
    }

    public int getCurrentRound() {
        return currentRound;
    }

    /**
     * Set the current round number
     */
    public void setCurrentRound(int round) {
        this.currentRound = round;
    }

    public String getMaskedWord() {
        return maskedWord;
    }

    /**
     * Get the number of guesses left for a player
     */
    public int getGuessesLeft(String username) {
        return playerGuessesLeft.getOrDefault(username, 5); // Default to 5 if not set
    }

    /**
     * Decrement the number of guesses left for a player
     */
    public void decrementGuessesLeft(String username) {
        int left = getGuessesLeft(username);
        if (left > 0) {
            playerGuessesLeft.put(username, left - 1);
        }
    }

    /**
     * Reset guesses left for all players at the start of a round
     */
    public void resetGuessesLeftForAll(java.util.Collection<String> usernames, int maxGuesses) {
        for (String user : usernames) {
            playerGuessesLeft.put(user, maxGuesses);
        }
    }

    /**
     * Get the number of guesses left for the current player (for backward compatibility)
     */
    public int getGuessesLeft() {
        return getGuessesLeft(username);
    }

    /**
     * Decrement guesses left for the current player (for backward compatibility)
     */
    public void decrementGuessesLeft() {
        decrementGuessesLeft(username);
    }

    public boolean isRoundActive() {
        return roundActive;
    }

    /**
     * Get/set round wins for this player (for multi-player display)
     */
    public int getRoundsWon() {
        return roundsWon;
    }

    public void setRoundsWon(int wins) {
        this.roundsWon = wins;
    }

    public void setWinner(boolean winner) {
        isWinner = winner;
    }

    public boolean isWinner() {
        return isWinner;
    }

    public Set<Character> getGuessedLetters() {
        return guessedLetters;
    }

    /**
     * Get the current round duration in seconds
     */
    public int getRoundDurationSeconds() {
        return roundDurationSeconds;
    }

    /**
     * Set a new round duration in seconds
     * This will apply to any future or ongoing rounds
     */
    public void setRoundDurationSeconds(int seconds) {
        if (seconds >= 10 && seconds <= 300) { // Keep within reasonable limits: 10s to 5min
            System.out.println("[GameModel] Round duration changed from " +
                    this.roundDurationSeconds + "s to " + seconds + "s");
            this.roundDurationSeconds = seconds;
        } else {
            System.err.println("[GameModel] Invalid round duration: " + seconds +
                    "s (must be between 10s and 300s)");
        }
    }

    public boolean needsNewWordForNextRound() {
        return needsNewWordForNextRound;
    }

    public void setNeedsNewWordForNextRound(boolean value) {
        needsNewWordForNextRound = value;
    }
}