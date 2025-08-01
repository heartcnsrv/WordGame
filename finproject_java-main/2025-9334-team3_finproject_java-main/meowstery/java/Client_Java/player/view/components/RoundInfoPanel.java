package Client_Java.player.view.components;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionListener;

/**
 * RoundInfoPanel - A component that displays the current round number
 * and timer in the Meowstery game.
 */
public class RoundInfoPanel extends JPanel {
    // Constants
    private static final int TOTAL_ROUNDS = 3;
    
    // UI components
    private JLabel timerLabel;
    private JLabel roundLabel;
    private int currentRound;
    private int timeRemaining;
    private Font customFont;
    
    /**
     * Constructor - Creates a panel to display round information and timer
     * 
     * @param customFont Font to use for display
     */
    public RoundInfoPanel(Font customFont) {
        this.customFont = customFont != null ? 
                          customFont.deriveFont(Font.BOLD, 48f) : 
                          new Font("SansSerif", Font.BOLD, 48);
        this.currentRound = 1;
        this.timeRemaining = 30;
        
        // Initialize panel properties
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        
        // Create timer panel (left side)
        JPanel timerPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        timerPanel.setBackground(Color.WHITE);
        timerLabel = new JLabel(String.valueOf(timeRemaining));
        timerLabel.setFont(this.customFont);
        timerPanel.add(timerLabel);
        
        // Create round panel (center)
        JPanel roundPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        roundPanel.setBackground(Color.WHITE);
        roundLabel = new JLabel("Round " + currentRound);
        roundLabel.setFont(this.customFont.deriveFont(Font.BOLD, 72f));
        roundLabel.setHorizontalAlignment(SwingConstants.CENTER);
        roundPanel.add(roundLabel);
        
        // Add panels to main layout
        add(timerPanel, BorderLayout.WEST);
        add(roundPanel, BorderLayout.CENTER);
    }
    
    /**
     * Update the timer display
     * 
     * @param timeLeft Seconds remaining in the round
     */
    public void updateTimer(int timeLeft) {
        this.timeRemaining = timeLeft;
        timerLabel.setText(String.valueOf(timeRemaining));
        
        // Change color to red when time is running out
        if (timeRemaining <= 10) {
            timerLabel.setForeground(Color.RED);
        } else {
            timerLabel.setForeground(Color.BLACK);
        }
        
        revalidate();
        repaint();
    }
    
    /**
     * Update the round display
     * 
     * @param round Current round number
     */
    public void updateRound(int round) {
        this.currentRound = round;
        roundLabel.setText("Round " + currentRound);
        revalidate();
        repaint();
    }
    
    /**
     * Reset the timer for a new round
     * 
     * @param initialTime Initial time for the round in seconds
     */
    public void resetTimer(int initialTime) {
        this.timeRemaining = initialTime;
        timerLabel.setText(String.valueOf(timeRemaining));
        timerLabel.setForeground(Color.BLACK);
        revalidate();
        repaint();
    }
    
    /**
     * Create a timer to update the time display
     * 
     * @param delay Delay between updates in milliseconds
     * @param listener ActionListener to handle timer events
     * @return A new Timer object
     */
    public Timer createTimer(int delay, ActionListener listener) {
        return new Timer(delay, listener);
    }
    
    /**
     * Get the current round number
     * 
     * @return Current round number
     */
    public int getCurrentRound() {
        return currentRound;
    }
    
    /**
     * Get the time remaining
     * 
     * @return Time remaining in seconds
     */
    public int getTimeRemaining() {
        return timeRemaining;
    }
    
    /**
     * Check if the time is up
     * 
     * @return true if no time remains
     */
    public boolean isTimeUp() {
        return timeRemaining <= 0;
    }
} 