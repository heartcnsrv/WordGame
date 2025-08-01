package Client_Java.player.view;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.io.IOException;

public class LobbyView extends JFrame {
    private static final int ICON_WIDTH = 300;
    private static final int ICON_HEIGHT = 300;

    private JLabel messageLabel;
    private JLabel statusLabel;
    private JLabel playersLabel;
    private Timer animationTimer;
    private int dotCount = 0;
    private JPanel centerPanel;
    private Timer dotsTimer;
    private String originalMessage;
    private JButton restartButton;
    private JLabel debugLabel;
    private JLabel countdownLabel;
    private JButton mainMenuButton;
    private JLabel matchmakingTimerLabel;
    private Font customFont;

    public LobbyView() {
        loadCustomFont();
        setTitle("Lobby");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1100, 700);
        setLocationRelativeTo(null);

        // Use absolute positioning for simplicity
        JPanel contentPane = new JPanel(null);
        contentPane.setBackground(Color.WHITE);
        setContentPane(contentPane);

        // Load and scale cat images (first try classpath, then res/cats folder)
        ImageIcon topLeftCat = loadAndScaleIcon("images/cat1.png", "res/images/cat1.png");
        ImageIcon topRightCat = loadAndScaleIcon("images/cat2.png", "res/images/cat2.png");
        ImageIcon bottomLeftCat = loadAndScaleIcon("images/cat3.png", "res/images/cat3.png");
        ImageIcon bottomRightCat = loadAndScaleIcon("images/cat4.png", "res/images/cat4.png");

        // Place cats in corners
        addCatLabel(contentPane, topLeftCat, 20, 20);
        addCatLabel(contentPane, topRightCat, getWidth() - ICON_WIDTH - 20, 20);
        addCatLabel(contentPane, bottomLeftCat, 20, getHeight() - ICON_HEIGHT - 20);
        addCatLabel(contentPane, bottomRightCat, getWidth() - ICON_WIDTH - 20,
                getHeight() - ICON_HEIGHT - 20);

        // Center panel for messages with a fixed size
        centerPanel = new JPanel();
        centerPanel.setLayout(new BoxLayout(centerPanel, BoxLayout.Y_AXIS));
        centerPanel.setBackground(new Color(255, 255, 255, 240)); // More opaque background
        centerPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 200, 200), 1),
                BorderFactory.createEmptyBorder(20, 20, 20, 20) // Add padding inside the panel
        ));

        // Main waiting message
        messageLabel = new JLabel("Waiting for players");
        messageLabel.setFont(customFont.deriveFont(24f));
        messageLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        centerPanel.add(messageLabel);

        // Matchmaking timer label (hidden by default)
        matchmakingTimerLabel = new JLabel();
        matchmakingTimerLabel.setFont(customFont.deriveFont(38f));
        matchmakingTimerLabel.setForeground(Color.BLACK); // Default color
        matchmakingTimerLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        matchmakingTimerLabel.setVisible(false);
        centerPanel.add(matchmakingTimerLabel);
        centerPanel.add(Box.createRigidArea(new Dimension(0, 10))); // Reduced spacing

        // Status label
        statusLabel = new JLabel("Game Status: Waiting");
        statusLabel.setFont(customFont.deriveFont(18f));
        statusLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Players label
        playersLabel = new JLabel("Players: Waiting for opponent...");
        playersLabel.setFont(customFont.deriveFont(18f));
        playersLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Countdown label (hidden by default)
        countdownLabel = new JLabel("");
        countdownLabel.setFont(customFont.deriveFont(36f));
        countdownLabel.setForeground(new Color(0, 0, 0));
        countdownLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        countdownLabel.setVisible(false);
        centerPanel.add(countdownLabel);

        // Add components to center panel with spacing
        centerPanel.add(Box.createVerticalGlue());
        centerPanel.add(messageLabel);
        centerPanel.add(Box.createRigidArea(new Dimension(0, 30))); // Increase spacing
        centerPanel.add(statusLabel);
        centerPanel.add(Box.createRigidArea(new Dimension(0, 20))); // Increase spacing
        centerPanel.add(playersLabel);
        centerPanel.add(Box.createVerticalGlue());

        // Position the center panel with more space
        int panelWidth = 600; // Wider panel
        int panelHeight = 300; // Taller panel
        centerPanel.setBounds((getWidth() - panelWidth) / 2, (getHeight() - panelHeight) / 2,
                panelWidth, panelHeight);
        contentPane.add(centerPanel);

        // Timer for animating dots
        animationTimer = new Timer(500, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dotCount = (dotCount + 1) % 4; // cycle from 0 to 3 dots
                StringBuilder dots = new StringBuilder();
                for (int i = 0; i < dotCount; i++) {
                    dots.append('.');
                }
                String currentText = messageLabel.getText();
                if (currentText.startsWith("Waiting")) {
                    messageLabel.setText("Waiting for players" + dots);
                }
            }
        });
        animationTimer.start();

        // Adjust component positions on resize
        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                int w = getContentPane().getWidth();
                int h = getContentPane().getHeight();
                // reposition cats
                contentPane.getComponent(0).setLocation(20, 20);
                contentPane.getComponent(1).setLocation(w - ICON_WIDTH - 20, 20);
                contentPane.getComponent(2).setLocation(20, h - ICON_HEIGHT - 20);
                contentPane.getComponent(3).setLocation(w - ICON_WIDTH - 20,
                        h - ICON_HEIGHT - 20);
                // reposition center panel
                centerPanel.setBounds((w - panelWidth) / 2, (h - panelHeight) / 2,
                        panelWidth, panelHeight);
            }
        });

        // Timer for waiting message animation
        dotsTimer = new Timer(500, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dotCount = (dotCount + 1) % 4; // cycle from 0 to 3 dots
                StringBuilder dots = new StringBuilder();
                for (int i = 0; i < dotCount; i++) {
                    dots.append('.');
                }
                String currentText = messageLabel.getText();
                if (currentText.startsWith("Waiting")) {
                    messageLabel.setText("Waiting for players" + dots);
                }
            }
        });
        dotsTimer.start();
    }

    private void addCatLabel(JPanel panel, ImageIcon icon, int x, int y) {
        JLabel label = new JLabel(icon);
        label.setBounds(x, y, icon.getIconWidth(), icon.getIconHeight());
        panel.add(label);
    }

    /**
     * Loads an ImageIcon from classpath or file, then scales it to ICON_WIDTH x
     * ICON_HEIGHT.
     */
    private ImageIcon loadAndScaleIcon(String cpPath, String filePath) {
        ImageIcon icon;
        // Try classpath
        java.net.URL imgURL = getClass().getClassLoader().getResource(cpPath);
        if (imgURL != null) {
            icon = new ImageIcon(imgURL);
        } else {
            File f = new File(filePath);
            if (f.exists()) {
                icon = new ImageIcon(f.getAbsolutePath());
            } else {
                System.err.println("Cat image not found: classpath=" + cpPath + ", file=" + filePath);
                icon = new ImageIcon();
            }
        }
        // Scale image
        Image img = icon.getImage().getScaledInstance(ICON_WIDTH, ICON_HEIGHT, Image.SCALE_SMOOTH);
        return new ImageIcon(img);
    }

    /**
     * Update the waiting message display
     */
    public void updateWaitingMessage(String message) {
        if (message == null) {
            messageLabel.setText("Waiting for players...");
        } else {
            messageLabel.setText(message);

            // Change color based on message content
            if (message.contains("ERROR") || message.contains("failed") || message.contains("Failed")) {
                messageLabel.setForeground(new Color(200, 0, 0)); // Red for errors
            } else if (message.contains("Connected") || message.contains("starting") || message.contains("Starting")) {
                messageLabel.setForeground(new Color(0, 150, 0)); // Green for positive messages
            } else if (message.contains("Waiting")) {
                messageLabel.setForeground(new Color(0, 0, 150)); // Blue for waiting
            } else {
                messageLabel.setForeground(Color.BLACK); // Default color
            }
        }

        // Start the animation for waiting messages
        if (message != null && message.contains("Waiting")) {
            if (dotsTimer.isRunning() == false) {
                dotsTimer.start();
            }
        } else {
            dotsTimer.stop();
            originalMessage = message;
        }

        // Explicitly call revalidate and repaint to refresh the panel
        centerPanel.revalidate();
        centerPanel.repaint();
    }

    /**
     * Update the game status displayed to the user
     */
    public void updateStatus(String status) {
        if (status == null) {
            statusLabel.setText("Game Status: Unknown");
            return;
        }

        String displayStatus;
        switch (status) {
            case "WAITING":
                displayStatus = "Waiting for Players";
                statusLabel.setForeground(new Color(0, 0, 150)); // Dark blue
                break;
            case "PLAYING":
                displayStatus = "Game Starting";
                statusLabel.setForeground(new Color(0, 150, 0)); // Dark green
                break;
            case "CONNECTING":
                displayStatus = "Connecting...";
                statusLabel.setForeground(new Color(150, 100, 0)); // Orange
                break;
            case "RETRY":
                displayStatus = "Connection Failed - Retrying";
                statusLabel.setForeground(new Color(150, 0, 0)); // Dark red
                break;
            case "ERROR":
                displayStatus = "Connection Error";
                statusLabel.setForeground(new Color(200, 0, 0)); // Bright red
                break;
            default:
                displayStatus = status;
                statusLabel.setForeground(Color.BLACK);
        }

        statusLabel.setText("Game Status: " + displayStatus);

        // Explicitly call revalidate and repaint to refresh the panel
        centerPanel.revalidate();
        centerPanel.repaint();
    }

    /**
     * Update the list of players in the session
     */
    public void updatePlayersList(String[] players) {
        if (players == null || players.length == 0) {
            playersLabel.setText("Players: Waiting for players...");
            playersLabel.setForeground(Color.GRAY);
        } else if (players.length == 1) {
            playersLabel.setText("Players: " + players[0] + " (Waiting for opponent)");
            playersLabel.setForeground(new Color(0, 0, 150)); // Blue
        } else {
            StringBuilder playersList = new StringBuilder("<html>Players: <br>");
            for (int i = 0; i < players.length; i++) {
                // Bold the player names
                playersList.append("• <b>").append(players[i]).append("</b>");
                if (i < players.length - 1) {
                    playersList.append("<br>");
                }
            }
            playersList.append("</html>");
            playersLabel.setText(playersList.toString());
            playersLabel.setForeground(new Color(0, 150, 0)); // Green for complete player list
        }

        // Explicitly call revalidate and repaint to refresh the panel
        centerPanel.revalidate();
        centerPanel.repaint();
    }

    /**
     * Show an error message to the user
     */
    public void showError(String errorMessage) {
        // No pop-up needed; UI already updates error state elsewhere
        System.out.println("[LobbyView] Suppressed pop-up: " + errorMessage);
    }

    /**
     * Adds a restart button to the center panel
     */
    public void addRestartButton(ActionListener listener) {
        // Remove existing restart button if it exists
        if (restartButton != null) {
            centerPanel.remove(restartButton);
        }

        // Create new restart button
        restartButton = new JButton("Find Match Again");
        restartButton.setFont(customFont.deriveFont(16f));
        restartButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        restartButton.setBackground(new Color(0, 150, 0));
        restartButton.setForeground(Color.WHITE);
        restartButton.setFocusPainted(false);
        restartButton.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        restartButton.setMaximumSize(new Dimension(250, 40));

        // Add action listener
        restartButton.addActionListener(listener);

        // Add to center panel with spacing
        centerPanel.add(Box.createRigidArea(new Dimension(0, 20)));
        centerPanel.add(restartButton);
        
        // Add spacing between buttons
        centerPanel.add(Box.createRigidArea(new Dimension(0, 10)));

        // Update the message
        updateWaitingMessage("No meow found");

        // Refresh the panel
        centerPanel.revalidate();
        centerPanel.repaint();
    }

    public void hideCountdown() {
        countdownLabel.setVisible(false);
        messageLabel.setVisible(true);
        // Optionally restart dotsTimer if needed
        if (messageLabel.getText().contains("Waiting")) {
            dotsTimer.start();
        }
    }

    /**
     * Show a prominent timer for matchmaking
     * @param seconds The number of seconds remaining
     */
    public void showMatchmakingTimer(int seconds) {
        matchmakingTimerLabel.setText(seconds + " seconds remaining");
        matchmakingTimerLabel.setVisible(true);
        
        // Remove border to avoid covering the timer
        matchmakingTimerLabel.setBorder(null);
        
        // Change color based on time remaining
        if (seconds <= 5) {
            matchmakingTimerLabel.setForeground(new Color(200, 0, 0)); // Red when low on time
        } else if (seconds <= 10) {
            matchmakingTimerLabel.setForeground(new Color(255, 200, 0)); // Yellow when time is getting low
        } else {
            matchmakingTimerLabel.setForeground(Color.BLACK); // Black for normal time
        }
        
        // Make font a bit larger for better visibility
        matchmakingTimerLabel.setFont(customFont.deriveFont(38f));
        
        // Explicitly call revalidate and repaint to refresh the panel
        centerPanel.revalidate();
        centerPanel.repaint();
    }
    
    /**
     * Hide the matchmaking timer
     */
    public void hideMatchmakingTimer() {
        matchmakingTimerLabel.setVisible(false);
        
        // Explicitly call revalidate and repaint to refresh the panel
        centerPanel.revalidate();
        centerPanel.repaint();
    }

    /**
     * Adds a main menu button to the center panel
     */
    public void addMainMenuButton(ActionListener listener) {
        // Remove existing button if present
        if (mainMenuButton != null) {
            centerPanel.remove(mainMenuButton);
        }

        // Create and add the new button
        mainMenuButton = new JButton("Return to Main Menu");
        mainMenuButton.setFont(customFont.deriveFont(16f));
        mainMenuButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        mainMenuButton.setMaximumSize(new Dimension(250, 40));
        mainMenuButton.setBackground(new Color(230, 230, 230));
        mainMenuButton.setForeground(Color.BLACK);
        mainMenuButton.setFocusPainted(false);
        mainMenuButton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 200, 200), 1),
                BorderFactory.createEmptyBorder(5, 10, 5, 10)
        ));
        
        // Add hover effect
        mainMenuButton.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                mainMenuButton.setBackground(new Color(220, 220, 220));
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                mainMenuButton.setBackground(new Color(230, 230, 230));
            }
        });

        mainMenuButton.addActionListener(listener);
        centerPanel.add(mainMenuButton);
        centerPanel.revalidate();
        centerPanel.repaint();
    }
    
    /**
     * Removes the restart button if it exists
     */
    public void removeRestartButton() {
        if (restartButton != null) {
            centerPanel.remove(restartButton);
            restartButton = null;
            centerPanel.revalidate();
            centerPanel.repaint();
        }
    }
    
    /**
     * Removes the main menu button if it exists
     */
    public void removeMainMenuButton() {
        if (mainMenuButton != null) {
            centerPanel.remove(mainMenuButton);
            mainMenuButton = null;
            centerPanel.revalidate();
            centerPanel.repaint();
        }
    }

    /**
     * Load the custom font for the application
     */
    private void loadCustomFont() {
        try {
            // Try multiple possible paths for the font
            File fontFile = new File("2025-9334-team3_finproject_java-main/meowstery/res/Barriecito-Regular.ttf");
            if (!fontFile.exists()) {
                fontFile = new File("meowstery/res/Barriecito-Regular.ttf");
            }
            if (!fontFile.exists()) {
                fontFile = new File("res/Barriecito-Regular.ttf");
            }

            if (fontFile.exists()) {
                customFont = Font.createFont(Font.TRUETYPE_FONT, fontFile).deriveFont(36f);
                GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
                ge.registerFont(customFont);
                System.out.println("Successfully loaded Barriecito-Regular font from: " + fontFile.getAbsolutePath());
            } else {
                System.out.println("Could not find Barriecito-Regular.ttf font file");
                customFont = new Font("SansSerif", Font.BOLD, 36);
            }
        } catch (FontFormatException | IOException e) {
            System.out.println("Error loading font: " + e.getMessage());
            customFont = new Font("SansSerif", Font.BOLD, 36);
        }
    }
}