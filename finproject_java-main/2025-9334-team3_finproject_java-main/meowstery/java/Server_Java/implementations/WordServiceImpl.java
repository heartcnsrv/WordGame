package Server_Java.implementations;

import service.WordServicePOA;
import Server_Java.dbobj.WordServiceDAO;
import java.util.List;
import java.sql.Connection;
import Server_Java.dbconnection.DBConnect;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.ArrayList;

public class WordServiceImpl extends WordServicePOA {
    // Cache of game words to ensure consistency
    private static final Map<String, String> gameWordCache = new HashMap<>();
    // Cache of game round numbers to track rounds
    private static final Map<String, Integer> gameRoundCache = new HashMap<>();
    
    public WordServiceImpl() {
        // Initialize words if empty on startup
        WordServiceDAO.initializeWordsIfEmpty();
        System.out.println("[WordServiceImpl] Initialized");
    }
    
    @Override
    public String getRandomWord(String gameId) {
        System.out.println("[WordServiceImpl] Getting random word for game: " + gameId);
        
        // Synchronize access to the cache map to prevent race conditions
        synchronized(gameWordCache) {
            // Check cache first - only use cache if we have a valid entry
            if (gameWordCache.containsKey(gameId)) {
                String cachedWord = gameWordCache.get(gameId);
                System.out.println("[WordServiceImpl] Returning cached word for game " + gameId + ": " + cachedWord);
                return cachedWord;
            }
            
            // Get from DAO
            String word = WordServiceDAO.getRandomWord(gameId);
            
            // Cache it
            if (word != null) {
                gameWordCache.put(gameId, word);
                System.out.println("[WordServiceImpl] Cached word for game " + gameId + ": " + word);
            }
            
            return word;
        }
    }
    
    @Override
    public void markWordAsUsed(String word, String gameId) {
        System.out.println("[WordServiceImpl] Marking word as used: " + word + " for game: " + gameId);
        try {
            int round = getGameRound(gameId);
            
            // Update round cache
            gameRoundCache.put(gameId, round);
            
            // Mark the word as used in the DAO
            WordServiceDAO.markWordAsUsed(word, gameId, round);

            WordServiceDAO.markWordAsGuessed(gameId);
            
            // Make sure it's in our cache
            if (!gameWordCache.containsKey(gameId) || !gameWordCache.get(gameId).equals(word)) {
                System.out.println("[WordServiceImpl] Updating cached word for game " + gameId + " to: " + word);
                gameWordCache.put(gameId, word);
            }
        } catch (Exception e) {
            System.err.println("[WordServiceImpl] Warning: Could not mark word as used: " + e.getMessage());
            // Still cache the word even if operation fails
            gameWordCache.put(gameId, word);
        }
    }
    
    private int getGameRound(String gameId) {
        // Check the cache first
        if (gameRoundCache.containsKey(gameId)) {
            return gameRoundCache.get(gameId);
        }
        
        try (Connection conn = DBConnect.getConnection()) {
            String query = "SELECT currentRound FROM gameservice WHERE gameId = ?";
            
            try (PreparedStatement stmt = conn.prepareStatement(query)) {
                stmt.setString(1, gameId);
                ResultSet rs = stmt.executeQuery();
                
                if (rs.next()) {
                    int round = rs.getInt("currentRound");
                    gameRoundCache.put(gameId, round);
                    return round;
                }
            }
        } catch (SQLException e) {
            System.err.println("[WordServiceImpl] Error getting game round: " + e.getMessage());
        }
        
        return 1; // Default to round 1 if not found
    }

    public int getWordLength(String gameId) {
        // Get the word directly or from cache
        String word = getRandomWord(gameId);
        if (word != null) {
            return word.length();
        }
        return 0;
    }

    public List<Integer> checkLetterInWord(String gameId, char letter) {
        // Convert letter to uppercase for consistency
        char upperLetter = Character.toUpperCase(letter);
        List<Integer> positions = new ArrayList<>();
        
        // Try to get the word from cache first
        String word = null;
        if (gameWordCache.containsKey(gameId)) {
            word = gameWordCache.get(gameId);
        } else {
            // If not in cache, get it and cache it
            word = getRandomWord(gameId);
        }
        
        if (word != null) {
            // Find all positions where the letter appears
            for (int i = 0; i < word.length(); i++) {
                if (Character.toUpperCase(word.charAt(i)) == upperLetter) {
                    positions.add(i);
                }
            }
            System.out.println("[WordServiceImpl] Letter '" + upperLetter + "' found at positions " + positions + " in word: " + word);
        } else {
            System.err.println("[WordServiceImpl] No word found for game " + gameId + " when checking letter " + upperLetter);
        }
        
        return positions;
    }
    
    public boolean checkWordGuessed(String gameId, String guessedWord) {
        // Get the word from cache
        String word = null;
        if (gameWordCache.containsKey(gameId)) {
            word = gameWordCache.get(gameId);
        } else {
            // If not in cache, get it
            word = getRandomWord(gameId);
        }
        
        if (word != null) {
            boolean matches = word.equalsIgnoreCase(guessedWord);
            System.out.println("[WordServiceImpl] Checking if guessed word '" + guessedWord + 
                              "' matches actual word '" + word + "': " + matches);
            
            // If it matches, mark the word as guessed
            if (matches) {
                WordServiceDAO.markWordAsGuessed(gameId);
            }
            
            return matches;
        }
        
        System.err.println("[WordServiceImpl] No word found for game " + gameId + " when checking guess " + guessedWord);
        return false;
    }
    
    public void markWordAsGuessed(String gameId) {
        WordServiceDAO.markWordAsGuessed(gameId);
    }
    
    // Clear cache when a game ends
    public void clearGameWord(String gameId) {
        gameWordCache.remove(gameId);
        gameRoundCache.remove(gameId);
        System.out.println("[WordServiceImpl] Cleared word cache for game: " + gameId);
    }
    
    // Method to match interface
    @Override
    public String getNewWordForNextRound(String gameId) {
        System.out.println("[WordServiceImpl] Getting new word for next round in game: " + gameId);
        
        // Get current round - but DO NOT increment it automatically
        int currentRound = getGameRound(gameId);
        System.out.println("[WordServiceImpl] Current round is " + currentRound + ", preparing word for next round");
        
        // IMPORTANT: We do NOT auto-increment the round in the database here
        // That should only happen when a round actually finishes
        
        // Synchronize access to the cache
        synchronized(gameWordCache) {
            // Use DAO method to get a new word
            String word = WordServiceDAO.getNewWordForNextRound(gameId);
            
            // Cache it
            if (word != null) {
                gameWordCache.put(gameId, word);
                System.out.println("[WordServiceImpl] Cached new word for game " + gameId + ": " + word);
            }
            
            return word;
        }
    }
}
