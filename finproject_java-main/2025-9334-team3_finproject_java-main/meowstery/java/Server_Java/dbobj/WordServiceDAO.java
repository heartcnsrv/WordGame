package Server_Java.dbobj;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.HashSet;
import java.util.Set;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class WordServiceDAO {
    private static final Random random = new Random();
    
    // Track words used in games by gameId
    private static final Map<String, Set<String>> usedWordsPerGame = new ConcurrentHashMap<>();
    // Store active game words to ensure all players in the same game get the same word
    private static final Map<String, String> activeGameWords = new ConcurrentHashMap<>();
    // Track when a word was assigned to prevent reuse across sessions
    private static final Map<String, Long> wordAssignmentTimes = new ConcurrentHashMap<>();
    
    /**
     * Get a random word that hasn't been used in the current game
     */
    public static String getRandomWord(String gameId) {
        // First check if we already have a word for this game
        if (activeGameWords.containsKey(gameId)) {
            // Check if this word might be stale (older than 5 minutes)
            Long assignmentTime = wordAssignmentTimes.getOrDefault(gameId, 0L);
            long currentTime = System.currentTimeMillis();
            
            // If the word is more than 5 minutes old, get a new one
            if (currentTime - assignmentTime > 300000) { // 5 minutes
                System.out.println("[WordServiceDAO] Word for game " + gameId + " is stale, getting a new one");
                activeGameWords.remove(gameId);
                wordAssignmentTimes.remove(gameId);
            } else {
                String existingWord = activeGameWords.get(gameId);
                System.out.println("[WordServiceDAO] Returning existing word for game " + gameId + ": " + existingWord);
                return existingWord;
            }
        }
        
        // Initialize used words set for this game if needed
        Set<String> usedWords = usedWordsPerGame.computeIfAbsent(gameId, k -> new HashSet<>());
        
        try {
            // Read words directly from file instead of database
            List<String> availableWords = readWordsFromFile();
            if (availableWords.isEmpty()) {
                System.err.println("[WordServiceDAO] Error: No words found in words.txt");
                throw new IllegalStateException("No words available in words.txt");
            }
            
            // Log the current game ID and thread to help with debugging
            System.out.println("[WordServiceDAO] Selecting word for game " + gameId + " on thread " + 
                             Thread.currentThread().getId());
            
            // Filter out words that have been used in this game
            List<String> unusedWords = new ArrayList<>();
            for (String word : availableWords) {
                if (!usedWords.contains(word)) {
                    unusedWords.add(word);
                }
            }
            
            // If all words have been used, reset the used words for this game
            if (unusedWords.isEmpty()) {
                System.out.println("[WordServiceDAO] All words have been used in game " + gameId + ", resetting");
                usedWords.clear();
                unusedWords = new ArrayList<>(availableWords);
            }
            
            // Before selecting a word, log the current game state
            System.out.println("[WordServiceDAO] Current active words map: " + activeGameWords);
            
            // Pick a random word
            String newWord = unusedWords.get(random.nextInt(unusedWords.size()));
            
            // Ensure it's not the same as the previous word
            String previousWord = activeGameWords.get(gameId);
            int attempts = 0;
            while (newWord.equals(previousWord) && attempts < 10 && unusedWords.size() > 1) {
                System.out.println("[WordServiceDAO] Got same word as previous, trying again (" + attempts + ")");
                newWord = unusedWords.get(random.nextInt(unusedWords.size()));
                attempts++;
            }
            
            // Store as the active word for this game consistently
            synchronized(activeGameWords) {
                activeGameWords.put(gameId, newWord);
                wordAssignmentTimes.put(gameId, System.currentTimeMillis());
                System.out.println("[WordServiceDAO] Stored word '" + newWord + "' for game " + gameId + 
                                  " in activeGameWords map");
            }
            
            System.out.println("[WordServiceDAO] Selected new word for game " + gameId + ": " + newWord);
            return newWord;
            
        } catch (Exception e) {
            System.err.println("[WordServiceDAO] Error getting random word: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Failed to get word: " + e.getMessage(), e);
        }
    }
    
    /**
     * Read words directly from the words.txt file
     */
    private static List<String> readWordsFromFile() {
        List<String> words = new ArrayList<>();
        String filePath = "meowstery/res/words.txt";
        
        // Try to check file existence first
        java.io.File wordFile = new java.io.File(filePath);
        if (!wordFile.exists()) {
            System.err.println("[WordServiceDAO] ERROR: words.txt file not found at: " + wordFile.getAbsolutePath());
            // Try backup locations
            String[] alternativePaths = {
                "res/words.txt",
                "words.txt",
                "./meowstery/res/words.txt",
                "../meowstery/res/words.txt"
            };
            
            for (String path : alternativePaths) {
                wordFile = new java.io.File(path);
                if (wordFile.exists()) {
                    filePath = path;
                    System.out.println("[WordServiceDAO] Found words file at alternative path: " + wordFile.getAbsolutePath());
                    break;
                }
            }
        } else {
            System.out.println("[WordServiceDAO] Words file found at: " + wordFile.getAbsolutePath());
        }
        
        try (java.io.BufferedReader reader = new java.io.BufferedReader(
                 new java.io.FileReader(filePath))) {
            
            String line;
            while ((line = reader.readLine()) != null) {
                String word = line.trim().toUpperCase();
                if (!word.isEmpty()) {
                    words.add(word);
                }
            }
            
            System.out.println("[WordServiceDAO] Read " + words.size() + " words from file");
        } catch (java.io.IOException e) {
            System.err.println("[WordServiceDAO] Error reading words file: " + e.getMessage());
            e.printStackTrace();
        }
        
        return words;
    }
    
    /**
     * Mark a word as used for a specific game and round
     */
    public static void markWordAsUsed(String word, String gameId, int roundNumber) {
        // Add to in-memory cache of used words to prevent reuse
        usedWordsPerGame.computeIfAbsent(gameId, k -> new HashSet<>()).add(word);
        
        // Make sure the word is set as the active word for this game
        if (!activeGameWords.containsKey(gameId) || !activeGameWords.get(gameId).equals(word)) {
            System.out.println("[WordServiceDAO] Updating active word for game " + gameId + " to: " + word);
            activeGameWords.put(gameId, word);
            wordAssignmentTimes.put(gameId, System.currentTimeMillis());
        }
        
        System.out.println("[WordServiceDAO] Marked word '" + word + "' as used for game " + 
                          gameId + " round " + roundNumber);
    }
    
    /**
     * Clean up used words for a game when it ends
     */
    public static void cleanupGameWords(String gameId) {
        usedWordsPerGame.remove(gameId);
        activeGameWords.remove(gameId);
        wordAssignmentTimes.remove(gameId);
        System.out.println("[WordServiceDAO] Cleaned up word tracking for game " + gameId);
    }
    
    /**
     * Method to update the word as guessed in the database
     */
    public static void markWordAsGuessed(String gameId) {
        System.out.println("[WordServiceDAO] markWordAsGuessed called for game " + gameId);
        
        // Get the current word
        String currentWord = activeGameWords.get(gameId);
        if (currentWord != null) {
            // Ensure the word is marked as used when it's guessed correctly
            usedWordsPerGame.computeIfAbsent(gameId, k -> new HashSet<>()).add(currentWord);
            System.out.println("[WordServiceDAO] Marked word '" + currentWord + "' as used for game " + gameId + " (guessed)");
            
            // Update the database to mark the word as guessed
            String sql = "UPDATE wordservice ws " +
                        "JOIN gameservice gs ON ws.gameId = gs.gameId " +
                        "SET ws.isGuessed = 1, ws.guessTime = CURRENT_TIMESTAMP " +
                        "WHERE gs.sessionId = ? AND ws.roundNumber = gs.currentRound";
            try (java.sql.Connection conn = Server_Java.dbconnection.DBConnect.getConnection();
                 java.sql.PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, gameId);
                int updated = ps.executeUpdate();
                System.out.println("[WordServiceDAO] Updated " + updated + " rows in database to mark word as guessed");
            } catch (Exception e) {
                System.err.println("[WordServiceDAO] Error marking word as guessed in database: " + e.getMessage());
            }
        }
    }
    
    /**
     * Initialize the words if needed
     * This is kept for backward compatibility but just ensures the words file exists
     */
    public static void initializeWordsIfEmpty() {
        System.out.println("[WordServiceDAO] Checking if words file exists");
        List<String> words = readWordsFromFile();
        System.out.println("[WordServiceDAO] Words file contains " + words.size() + " words");
    }
    
    /**
     * Get a new word for the next round, ensuring it's different from the current word
     */
    public static String getNewWordForNextRound(String gameId) {
        String oldWord = null;
        String newWord = null;
        
        // Synchronize this entire operation to prevent race conditions
        synchronized(activeGameWords) {
            // First get the current word before removing it
            oldWord = activeGameWords.get(gameId);
            System.out.println("[WordServiceDAO] Current word for game " + gameId + " is: " + oldWord);
            
            if (oldWord != null) {
                // Always mark the old word as used to prevent it from being chosen again
                usedWordsPerGame.computeIfAbsent(gameId, k -> new HashSet<>()).add(oldWord);
                System.out.println("[WordServiceDAO] Marked word '" + oldWord + "' as used for game " + gameId);
            }
            
            // Read all available words
            List<String> availableWords = readWordsFromFile();
            if (availableWords.isEmpty()) {
                System.err.println("[WordServiceDAO] Error: No words found in words.txt for next round");
                throw new IllegalStateException("No words available in words.txt for next round");
            }
            
            // Get used words for this game
            Set<String> usedWords = usedWordsPerGame.computeIfAbsent(gameId, k -> new HashSet<>());
            System.out.println("[WordServiceDAO] Words used so far in game " + gameId + ": " + usedWords);
            
            // Filter out words that have been used
            List<String> unusedWords = new ArrayList<>();
            for (String word : availableWords) {
                if (!usedWords.contains(word)) {
                    unusedWords.add(word);
                }
            }
            
            // If all words have been used, reset but exclude the last word
            if (unusedWords.isEmpty() || unusedWords.size() < 2) {
                System.out.println("[WordServiceDAO] Too few unused words, resetting except for last word");
                usedWords.clear();
                // Keep only the old word as used
                if (oldWord != null) {
                    usedWords.add(oldWord);
                }
                
                // Recreate unused words list
                unusedWords = new ArrayList<>();
                for (String word : availableWords) {
                    if (!usedWords.contains(word)) {
                        unusedWords.add(word);
                    }
                }
            }
            
            // Get a completely different word
            newWord = unusedWords.get(random.nextInt(unusedWords.size()));
            
            // Double-check it's not the same as the old word
            int attempts = 0;
            while (newWord.equals(oldWord) && attempts < 5 && unusedWords.size() > 1) {
                System.out.println("[WordServiceDAO] Got same word again, retrying selection...");
                newWord = unusedWords.get(random.nextInt(unusedWords.size()));
                attempts++;
            }
            
            // IMPORTANT: First update the database BEFORE updating in-memory cache
            // This ensures database consistency first
            try (java.sql.Connection conn = Server_Java.dbconnection.DBConnect.getConnection()) {
                // Get the numeric gameId (long) and roundNumber
                String getGameRow = "SELECT gameId, currentRound FROM gameservice WHERE sessionId = ?";
                long numericGameId = -1;
                int roundNumber = 1;
                try (java.sql.PreparedStatement ps = conn.prepareStatement(getGameRow)) {
                    ps.setString(1, gameId);
                    try (java.sql.ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            numericGameId = rs.getLong("gameId");
                            roundNumber = rs.getInt("currentRound"); // use current round
                        }
                    }
                }
                
                if (numericGameId != -1) {
                    // Ensure the row exists for the current round with proper start time
                    ensureRoundRowExists(numericGameId, roundNumber);
                    
                    // Now that database is updated, update the in-memory cache
                    activeGameWords.put(gameId, newWord);
                    wordAssignmentTimes.put(gameId, System.currentTimeMillis());
                    System.out.println("[WordServiceDAO] NEXT ROUND: Stored word '" + newWord + "' for game " + 
                                      gameId + " in activeGameWords map");
                } else {
                    System.err.println("[WordServiceDAO] Could not find numeric gameId for session " + gameId);
                }
            } catch (Exception e) {
                System.err.println("[WordServiceDAO] Error updating database for new word: " + e.getMessage());
                e.printStackTrace();
            }
        }
    
        System.out.println("[WordServiceDAO] Selected new word for next round: " + newWord +
                " (old word was: " + oldWord + ")");
        return newWord;
    }
    
    /**
     * Set a word for a specific game and round, and set roundStartTime to CURRENT_TIMESTAMP
     */
    public static void setWordForGameAndRoundWithStartTime(long gameId, int roundNumber) {
        String sql = "INSERT INTO wordservice (gameId, roundNumber, isGuessed, roundStartTime) VALUES (?, ?, 0, CURRENT_TIMESTAMP)";
        try (java.sql.Connection conn = Server_Java.dbconnection.DBConnect.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, gameId);
            ps.setInt(2, roundNumber);
            ps.executeUpdate();
            System.out.println("[WordServiceDAO] Set word for game " + gameId + ", round " + roundNumber + " with roundStartTime");
        } catch (Exception e) {
            System.err.println("[WordServiceDAO] Error setting word for game/round with start time: " + e.getMessage());
        }
    }
    
    public static void ensureRoundRowExists(long gameId, int roundNumber) {
        try (java.sql.Connection conn = Server_Java.dbconnection.DBConnect.getConnection()) {
            String checkSql = "SELECT COUNT(*) FROM wordservice WHERE gameId = ? AND roundNumber = ?";
            boolean exists = false;
            try (java.sql.PreparedStatement ps = conn.prepareStatement(checkSql)) {
                ps.setLong(1, gameId);
                ps.setInt(2, roundNumber);
                try (java.sql.ResultSet rs = ps.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        exists = true;
                    }
                }
            }
            if (!exists) {
                String insertSql = "INSERT INTO wordservice (gameId, roundNumber, isGuessed, roundStartTime) VALUES (?, ?, 0, CURRENT_TIMESTAMP)";
                try (java.sql.PreparedStatement ps = conn.prepareStatement(insertSql)) {
                    ps.setLong(1, gameId);
                    ps.setInt(2, roundNumber);
                    ps.executeUpdate();
                    System.out.println("[WordServiceDAO] Created round row for game " + gameId + ", round " + roundNumber);
                }
            }
        } catch (Exception e) {
            System.err.println("[WordServiceDAO] Error ensuring round row exists: " + e.getMessage());
        }
    }
    
    /**
     * Get the current word for a game from the in-memory cache
     */
    public static String getCurrentWordForGame(String gameId) {
        return activeGameWords.get(gameId);
    }
}