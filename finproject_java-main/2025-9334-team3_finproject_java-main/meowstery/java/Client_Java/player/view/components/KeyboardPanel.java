package Client_Java.player.view.components;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionListener;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * KeyboardPanel - A component that displays and manages an onscreen QWERTY keyboard
 * for the Meowstery game
 */
public class KeyboardPanel extends JPanel {
    // Keyboard layout
    private static final String[] KEYBOARD_ROWS = {
            "QWERTYUIOP",
            "ASDFGHJKL",
            "ZXCVBNM"
    };
    
    // UI components
    private Map<Character, JButton> keyboardButtons;
    private ActionListener letterButtonListener;
    private Font customFont;
    
    /**
     * Constructor - Creates a keyboard panel with default styling
     * 
     * @param customFont The font to use for keyboard buttons
     */
    public KeyboardPanel(Font customFont) {
        this.customFont = customFont != null ? 
                          customFont.deriveFont(Font.BOLD, 24f) : 
                          new Font("SansSerif", Font.BOLD, 24);
                          
        // Initialize panel properties
        setLayout(new GridLayout(3, 1, 10, 10));
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(800, 200));
        
        // Create keyboard layout
        createKeyboard();
    }

    /**
     * Create the keyboard UI with QWERTY layout
     */
    private void createKeyboard() {
        keyboardButtons = new HashMap<>();

        // Create a main panel to hold all rows
        JPanel keyboardContainer = new JPanel(new GridLayout(3, 1, 5, 5));
        keyboardContainer.setBackground(Color.WHITE);

        for (String row : KEYBOARD_ROWS) {
            JPanel rowPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 5));
            rowPanel.setBackground(Color.WHITE);

            // Add padding to center shorter rows
            if (row.length() < KEYBOARD_ROWS[0].length()) {
                rowPanel.add(Box.createHorizontalStrut((KEYBOARD_ROWS[0].length() - row.length()) * 35 / 2));
            }

            for (char c : row.toCharArray()) {
                JButton button = new JButton(String.valueOf(c));
                button.setFont(customFont);
                button.setPreferredSize(new Dimension(60, 60));
                button.setEnabled(true);
                button.setActionCommand(String.valueOf(c));
                button.addActionListener(e -> {
                    if (button.isEnabled() && letterButtonListener != null) {
                        letterButtonListener.actionPerformed(e);
                    }
                });

                rowPanel.add(button);
                keyboardButtons.put(c, button);
            }

            keyboardContainer.add(rowPanel);
        }

        // Add the keyboard container to this panel
        setLayout(new BorderLayout());
        add(keyboardContainer, BorderLayout.CENTER);
    }
    /**
     * Set the letter button listener
     * 
     * @param listener ActionListener that handles letter button clicks
     */
    public void setLetterButtonListener(ActionListener listener) {
        this.letterButtonListener = listener;
    }
    
    /**
     * Disable a specific letter button
     * 
     * @param letter The letter to disable
     * @param isCorrect Whether the letter is a correct guess
     */
    public void disableLetterButton(char letter, boolean isCorrect) {
        JButton button = keyboardButtons.get(Character.toUpperCase(letter));
        if (button != null) {
            button.setEnabled(false);
            if (isCorrect) {
                button.setBackground(Color.BLACK);
            } else {
                button.setBackground(Color.GRAY);
            }
            button.setForeground(Color.WHITE);
        }
    }
    
    /**
     * Update the UI to reflect guessed letters.
     * 
     * @param guessedLetters Set of letters that have been guessed
     * @param correctLetters Set of correctly guessed letters
     */
    public void updateGuessedLetters(Set<Character> guessedLetters, Set<Character> correctLetters) {
        if (guessedLetters == null) {
            return;
        }

        for (Character letter : guessedLetters) {
            char upperLetter = Character.toUpperCase(letter);
            JButton button = keyboardButtons.get(upperLetter);
            if (button != null) {
                button.setEnabled(false);
                
                if (correctLetters != null && correctLetters.contains(upperLetter)) {
                    button.setBackground(Color.BLACK);
                } else {
                    button.setBackground(Color.GRAY);
                }
                
                button.setForeground(Color.WHITE);
            }
        }
    }
    
    /**
     * Reset the keyboard to its initial state
     */
    public void reset() {
        for (JButton button : keyboardButtons.values()) {
            button.setEnabled(true);
            button.setBackground(UIManager.getColor("Button.background"));
            button.setForeground(Color.BLACK);
        }
        
        revalidate();
        repaint();
    }
    
    /**
     * Disable all keyboard buttons
     */
    public void disableAllButtons() {
        for (JButton button : keyboardButtons.values()) {
            button.setEnabled(false);
        }
    }
    
    /**
     * Get a specific letter button
     * 
     * @param letter The letter to get the button for
     * @return The JButton for the specified letter
     */
    public JButton getLetterButton(char letter) {
        return keyboardButtons.get(Character.toUpperCase(letter));
    }
} 