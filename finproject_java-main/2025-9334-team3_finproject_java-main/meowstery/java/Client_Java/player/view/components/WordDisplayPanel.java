package Client_Java.player.view.components;

import javax.swing.*;
import java.awt.*;

/**
 * WordDisplayPanel - A component that displays the masked word being guessed
 * in the Meowstery game.
 */
public class WordDisplayPanel extends JPanel {
    // UI components
    private JLabel[] letterLabels;
    private boolean[] revealedLetters;
    private int wordLength = 0;
    private Font customFont;
    
    /**
     * Constructor - Creates a word display panel with default styling
     * 
     * @param customFont The font to use for letter display
     */
    public WordDisplayPanel(Font customFont) {
        this.customFont = customFont != null ? 
                          customFont.deriveFont(Font.BOLD, 60f) : 
                          new Font("SansSerif", Font.BOLD, 60);
        
        // Initialize panel properties
        setLayout(new GridBagLayout());
        setBackground(Color.WHITE);
    }
    
    /**
     * Set the word length and initialize the display
     * 
     * @param length The length of the word to display
     */
    public void setWordLength(int length) {
        this.wordLength = length;
        this.revealedLetters = new boolean[length];
        
        // Remove any existing components
        removeAll();
        
        // Create new letter display
        JPanel placeholderPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 0));
        placeholderPanel.setBackground(Color.WHITE);
        
        letterLabels = new JLabel[length];
        for (int i = 0; i < length; i++) {
            JLabel letterLabel = new JLabel("_");
            letterLabel.setFont(customFont);
            letterLabel.setHorizontalAlignment(SwingConstants.CENTER);
            letterLabel.setPreferredSize(new Dimension(60, 80));
            letterLabel.setVerticalAlignment(SwingConstants.CENTER);
            letterLabels[i] = letterLabel;
            placeholderPanel.add(letterLabel);
        }
        
        // Center the placeholders
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1.0;
        gbc.weighty = 1.0;
        gbc.anchor = GridBagConstraints.CENTER;
        
        add(placeholderPanel, gbc);
        revalidate();
        repaint();
    }
    
    /**
     * Update the display with a masked word string
     * 
     * @param maskedWord The masked word string (e.g., "C_T")
     */
    public void updateWordDisplay(String maskedWord) {
        if (maskedWord == null || letterLabels == null) {
            return;
        }
        
        // Set the word length if not already set
        if (wordLength != maskedWord.length()) {
            setWordLength(maskedWord.length());
        }
        
        // Update each letter in the display
        for (int i = 0; i < maskedWord.length() && i < letterLabels.length; i++) {
            char c = maskedWord.charAt(i);
            if (c != '_') {
                letterLabels[i].setText(String.valueOf(c));
                revealedLetters[i] = true;
            } else {
                letterLabels[i].setText("_");
                revealedLetters[i] = false;
            }
        }
        
        revalidate();
        repaint();
    }
    
    /**
     * Reveal a specific letter in the word
     * 
     * @param letter The letter to reveal
     * @param position The position to reveal it at
     */
    public void revealLetter(char letter, int position) {
        if (position >= 0 && position < wordLength) {
            letterLabels[position].setText(String.valueOf(letter).toUpperCase());
            revealedLetters[position] = true;
            revalidate();
            repaint();
        }
    }
    
    /**
     * Check if all letters have been revealed
     * 
     * @return true if the word is completely revealed
     */
    public boolean isWordComplete() {
        for (boolean revealed : revealedLetters) {
            if (!revealed) {
                return false;
            }
        }
        return true;
    }
    
    /**
     * Reset the display to show no revealed letters
     */
    public void reset() {
        if (letterLabels != null) {
            for (int i = 0; i < letterLabels.length; i++) {
                letterLabels[i].setText("_");
                if (revealedLetters != null && i < revealedLetters.length) {
                    revealedLetters[i] = false;
                }
            }
        }
        revalidate();
        repaint();
    }
    
    /**
     * Get the current word as displayed
     * 
     * @return A string representing the currently displayed word
     */
    public String getDisplayedWord() {
        if (letterLabels == null) {
            return "";
        }
        
        StringBuilder sb = new StringBuilder();
        for (JLabel label : letterLabels) {
            sb.append(label.getText());
        }
        return sb.toString();
    }
} 