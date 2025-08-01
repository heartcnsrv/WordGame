package Client_Java.player.view.components;

import javax.swing.*;
import java.awt.*;
import java.util.HashMap;
import java.util.Map;

/**
 * PlayerScoresPanel - A component that displays player names and scores
 * in the Meowstery game.
 */
public class PlayerScoresPanel extends JPanel {
    // UI components
    private Map<String, JLabel> playerLabels;
    private Font customFont;
    
    /**
     * Constructor - Creates a panel to display player scores
     * 
     * @param playerNames Array of player names to display
     * @param customFont Font to use for display
     */
    public PlayerScoresPanel(String[] playerNames, Font customFont) {
        this.customFont = customFont != null ? 
                          customFont.deriveFont(Font.BOLD, 24f) : 
                          new Font("SansSerif", Font.BOLD, 24);
        
        // Initialize panel properties
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(20, 0, 0, 0));
        setPreferredSize(new Dimension(200, 300));
        
        // Initialize player labels map
        playerLabels = new HashMap<>();
        
        // Add a title to the panel
        JLabel titleLabel = new JLabel("Player Scores");
        titleLabel.setFont(this.customFont.deriveFont(Font.BOLD, 28f));
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        titleLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 20, 0));
        add(titleLabel);
        
        // Add player score labels
        if (playerNames != null) {
            for (String playerName : playerNames) {
                JLabel playerLabel = new JLabel(playerName + " - 0");
                playerLabel.setFont(this.customFont);
                playerLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
                playerLabel.setBorder(BorderFactory.createEmptyBorder(5, 0, 5, 0));
                
                add(playerLabel);
                playerLabels.put(playerName, playerLabel);
            }
        }
    }
    
    /**
     * Update a player's score
     * 
     * @param playerName The name of the player
     * @param score The new score to display
     */
    public void updateScore(String playerName, int score) {
        JLabel label = playerLabels.get(playerName);
        if (label != null) {
            label.setText(playerName + " - " + score);
        } else {
            // If player doesn't exist yet, add them
            JLabel playerLabel = new JLabel(playerName + " - " + score);
            playerLabel.setFont(customFont);
            playerLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
            playerLabel.setBorder(BorderFactory.createEmptyBorder(5, 0, 5, 0));
            
            add(playerLabel);
            playerLabels.put(playerName, playerLabel);
        }
        
        revalidate();
        repaint();
    }
    
    /**
     * Add a new player to the scoreboard
     * 
     * @param playerName The name of the player to add
     */
    public void addPlayer(String playerName) {
        if (!playerLabels.containsKey(playerName)) {
            JLabel playerLabel = new JLabel(playerName + " - 0");
            playerLabel.setFont(customFont);
            playerLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
            playerLabel.setBorder(BorderFactory.createEmptyBorder(5, 0, 5, 0));
            
            add(playerLabel);
            playerLabels.put(playerName, playerLabel);
            
            revalidate();
            repaint();
        }
    }
    
    /**
     * Remove a player from the scoreboard
     * 
     * @param playerName The name of the player to remove
     */
    public void removePlayer(String playerName) {
        JLabel label = playerLabels.get(playerName);
        if (label != null) {
            remove(label);
            playerLabels.remove(playerName);
            
            revalidate();
            repaint();
        }
    }
    
    /**
     * Get all player scores as a map
     * 
     * @return Map of player names to their scores
     */
    public Map<String, Integer> getAllScores() {
        Map<String, Integer> scores = new HashMap<>();
        
        for (Map.Entry<String, JLabel> entry : playerLabels.entrySet()) {
            String text = entry.getValue().getText();
            // Parse score from text like "PlayerName - 10"
            try {
                int score = Integer.parseInt(text.substring(text.lastIndexOf(' ') + 1));
                scores.put(entry.getKey(), score);
            } catch (Exception e) {
                scores.put(entry.getKey(), 0);
            }
        }
        
        return scores;
    }
    
    /**
     * Highlight a player's score (e.g., for the current player)
     * 
     * @param playerName The name of the player to highlight
     */
    public void highlightPlayer(String playerName) {
        JLabel label = playerLabels.get(playerName);
        if (label != null) {
            label.setForeground(new Color(0, 100, 0)); // Dark green
            label.setFont(customFont.deriveFont(Font.BOLD, 26f)); // Slightly larger
        }
    }
} 