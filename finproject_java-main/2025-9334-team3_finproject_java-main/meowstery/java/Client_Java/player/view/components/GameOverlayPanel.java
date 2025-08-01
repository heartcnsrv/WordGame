package Client_Java.player.view.components;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionListener;

/**
 * GameOverlayPanel - A component that displays overlay notifications
 */
public class GameOverlayPanel extends JPanel {
    // UI components
    private JLabel titleLabel;
    private JLabel messageLabel;
    private JLabel countdownLabel;
    private Timer countdownTimer;
    private Font customFont;
    
    /**
     * Constructor - Creates an overlay panel with default styling
     * 
     * @param customFont Font to use for display
     */
    public GameOverlayPanel(Font customFont) {
        this.customFont = customFont != null ? 
                          customFont.deriveFont(Font.BOLD, 36f) : 
                          new Font("SansSerif", Font.BOLD, 36);
        
        // Initialize panel properties
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.BLACK, 3),
                BorderFactory.createEmptyBorder(20, 30, 20, 30)));
        
        // Create title label
        titleLabel = new JLabel();
        titleLabel.setFont(this.customFont);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        // Create message label
        messageLabel = new JLabel();
        messageLabel.setFont(this.customFont.deriveFont(Font.PLAIN, 24f));
        messageLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        // Create countdown label
        countdownLabel = new JLabel();
        countdownLabel.setFont(this.customFont.deriveFont(Font.PLAIN, 18f));
        countdownLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        // Add spacing and components
        add(Box.createVerticalGlue());
        add(titleLabel);
        add(Box.createVerticalStrut(20));
        add(messageLabel);
        add(Box.createVerticalStrut(20));
        add(countdownLabel);
        add(Box.createVerticalGlue());
    }
    
    /**
     * Default constructor with a default font
     */
    public GameOverlayPanel() {
        this(null);
    }
    
    /**
     * Show round results with countdown to next round
     * 
     * @param won Whether the player won the round
     * @param actualWord The actual word for the round
     * @param countdownSeconds Seconds to countdown before next round
     * @param onCountdownComplete Action to perform when countdown completes
     */
    public void showRoundResults(boolean won, String actualWord, 
                                int countdownSeconds, Runnable onCountdownComplete) {
        // Update labels
        titleLabel.setText(won ? "Round Won!" : "Round Lost!");
        messageLabel.setText("The word was: " + actualWord);
        countdownLabel.setText("Next round in " + countdownSeconds + " seconds...");
        
        // Set up countdown timer
        if (countdownTimer != null) {
            countdownTimer.stop();
        }
        
        final int[] secondsLeft = { countdownSeconds };
        countdownTimer = new Timer(1000, e -> {
            secondsLeft[0]--;
            countdownLabel.setText("Next round in " + secondsLeft[0] + " seconds...");
            
            if (secondsLeft[0] <= 0) {
                countdownTimer.stop();
                if (onCountdownComplete != null) {
                    onCountdownComplete.run();
                }
            }
        });
        
        countdownTimer.start();
    }
} 