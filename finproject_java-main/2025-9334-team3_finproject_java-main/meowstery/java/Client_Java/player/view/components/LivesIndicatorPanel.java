package Client_Java.player.view.components;

import javax.swing.*;
import java.awt.*;

/**
 * LivesIndicatorPanel - A component that displays the number of guesses 
 * remaining (lives) in the Meowstery game.
 */
public class LivesIndicatorPanel extends JPanel {
    // Constants
    private static final int MAX_LIVES = 5;
    
    // UI components
    private JLabel lifeCounterLabel;
    private JLabel[] livesLabels;
    private int currentLives;
    private Font customFont;
    private ImageIcon pawIcon;
    
    /**
     * Constructor - Creates a panel to display remaining lives/guesses
     * 
     * @param customFont Font to use for display
     */
    public LivesIndicatorPanel(Font customFont) {
        this.customFont = customFont != null ? 
                          customFont.deriveFont(Font.BOLD, 36f) : 
                          new Font("SansSerif", Font.BOLD, 36);
        this.currentLives = MAX_LIVES;
        
        // Initialize panel properties
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        
        // Create the paw icon
        loadPawIcon();
        
        // Add life counter text
        lifeCounterLabel = new JLabel("Lives: " + currentLives);
        lifeCounterLabel.setFont(this.customFont);
        lifeCounterLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        lifeCounterLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 5, 0));
        add(lifeCounterLabel, BorderLayout.NORTH);
        
        // Add paw prints panel with more space between icons
        JPanel pawsPanel = new JPanel();
        pawsPanel.setLayout(new FlowLayout(FlowLayout.RIGHT, 10, 0)); // Add more horizontal gap (10px)
        pawsPanel.setBackground(Color.WHITE);
        pawsPanel.setBorder(BorderFactory.createEmptyBorder(5, 0, 5, 0));
        
        livesLabels = new JLabel[MAX_LIVES];
        for (int i = 0; i < MAX_LIVES; i++) {
            livesLabels[i] = new JLabel(pawIcon);
            pawsPanel.add(livesLabels[i]);
        }
        
        add(pawsPanel, BorderLayout.CENTER);
    }
    
    /**
     * Load the paw icon image
     */
    private void loadPawIcon() {
        try {
            // Try multiple possible paths for the paw image
            java.io.File iconFile = new java.io.File("meowstery/res/images/paw__print.png");
            if (!iconFile.exists()) {
                iconFile = new java.io.File("2025-9334-team3_finproject_java-main/meowstery/res/images/paw__print.png");
            }
            if (!iconFile.exists()) {
                iconFile = new java.io.File("res/images/paw__print.png");
            }
            
            if (iconFile.exists()) {
                System.out.println("Found paw print image at: " + iconFile.getAbsolutePath());
                pawIcon = new ImageIcon(iconFile.getAbsolutePath());
                
                // Resize the icon to 40x40
                Image img = pawIcon.getImage();
                Image resizedImg = img.getScaledInstance(45, 45, Image.SCALE_SMOOTH);
                pawIcon = new ImageIcon(resizedImg);
            } else {
                // Create a simple fallback icon if image not found
                System.out.println("Could not find paw print image, using fallback icon");
                pawIcon = createFallbackIcon();
            }
        } catch (Exception e) {
            // Create a simple fallback icon if there's an error
            System.err.println("Error loading paw icon: " + e.getMessage());
            e.printStackTrace();
            pawIcon = createFallbackIcon();
        }
    }
    
    /**
     * Create a simple fallback icon if the paw image can't be loaded
     */
    private ImageIcon createFallbackIcon() {
        // Create a simple oval shape as fallback
        int size = 40;
        java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(
                size, size, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        
        Graphics2D g2d = image.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setColor(Color.BLACK);
        g2d.fillOval(5, 5, size - 10, size - 10);
        g2d.dispose();
        
        return new ImageIcon(image);
    }
    
    /**
     * Update the number of lives/guesses remaining
     * 
     * @param lives Number of lives/guesses remaining
     */
    public void updateLives(int lives) {
        // Store old lives to handle transition
        int oldLives = this.currentLives;
        this.currentLives = Math.max(0, Math.min(lives, MAX_LIVES));
        
        // Update the counter label
        lifeCounterLabel.setText("Lives: " + currentLives);
        
        // Update the paw icons with visual effect
        for (int i = 0; i < MAX_LIVES; i++) {
            if (i < currentLives) {
                // This life is still active
                livesLabels[i].setVisible(true);
                livesLabels[i].setIcon(pawIcon);
            } else if (i >= oldLives) {
                // This life was already gone
                livesLabels[i].setVisible(false);
            } else {
                // This life was just lost, apply fade effect
                applyFadeEffect(livesLabels[i]);
            }
        }
        
        revalidate();
        repaint();
    }
    
    /**
     * Apply a fade effect to a life icon when it's lost
     * 
     * @param lifeLabel The JLabel to fade out
     */
    private void applyFadeEffect(JLabel lifeLabel) {
        // Create a grayed-out version of the paw icon
        if (pawIcon != null && pawIcon.getImage() != null) {
            Image img = pawIcon.getImage();
            
            // Create a grayscale version of the image
            java.awt.image.BufferedImage grayImage = new java.awt.image.BufferedImage(
                img.getWidth(null), img.getHeight(null), java.awt.image.BufferedImage.TYPE_INT_ARGB);
            
            Graphics2D g2d = grayImage.createGraphics();
            g2d.drawImage(img, 0, 0, null);
            g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.3f)); // 30% opacity
            g2d.setColor(new Color(200, 200, 200, 100)); // Semi-transparent light gray
            g2d.fillRect(0, 0, img.getWidth(null), img.getHeight(null));
            g2d.dispose();
            
            // Set the faded icon
            lifeLabel.setIcon(new ImageIcon(grayImage));
            
            // Keep visible but faded
            lifeLabel.setVisible(true);
            
            // Create a timer to hide the label after a short delay
            Timer fadeTimer = new Timer(800, e -> {
                lifeLabel.setVisible(false);
                ((Timer)e.getSource()).stop();
            });
            fadeTimer.setRepeats(false);
            fadeTimer.start();
        } else {
            // Fallback if we can't create the effect
            lifeLabel.setVisible(false);
        }
    }
    
    /**
     * Reset the lives counter to maximum
     */
    public void reset() {
        this.currentLives = MAX_LIVES;
        
        // Update the counter label
        lifeCounterLabel.setText("Lives: " + currentLives);
        
        // Restore all paw icons to their original state
        for (int i = 0; i < MAX_LIVES; i++) {
            livesLabels[i].setIcon(pawIcon);
            livesLabels[i].setVisible(true);
        }
        
        revalidate();
        repaint();
    }
    
    /**
     * Get the current number of lives
     * 
     * @return Current number of lives/guesses remaining
     */
    public int getCurrentLives() {
        return currentLives;
    }
    
    /**
     * Check if no lives remain
     * 
     * @return true if out of lives/guesses
     */
    public boolean isOutOfLives() {
        return currentLives <= 0;
    }
    
    /**
     * Take away one life
     */
    public void decrementLives() {
        updateLives(currentLives - 1);
    }
} 