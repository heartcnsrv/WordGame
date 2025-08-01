package Client_Java.player.view;

import Client_Java.player.view.components.*;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.io.IOException;
import java.util.Set;
import javax.swing.RepaintManager;

public class GameView {
    // Main frame and components
    public JFrame frame;
    private static Font customFont;
    private Component originalGlassPane;

    // Game components
    private KeyboardPanel keyboardPanel;
    private WordDisplayPanel wordDisplayPanel;
    private PlayerScoresPanel playerScoresPanel;
    private LivesIndicatorPanel livesPanel;
    private RoundInfoPanel roundInfoPanel;
    private GameOverlayPanel overlayPanel;

    // Game state
    private int currentRound = 1;
    private int timeRemaining = 30;
    private int wordLength = 0;
    private int livesRemaining = 5;
    private Timer gameTimer = new Timer(1000, e -> updateTimer()); // Initialize the gameTimer

    // Transition configuration
    private static final int ROUND_TRANSITION_SECONDS = 10;

    // Action listeners
    private ActionListener letterButtonListener;
    private ActionListener backButtonListener;
    private Runnable gameOverDialogListener;

    /**
     * Constructor - Creates the main game view
     *
     * @param players Array of player names in the game
     */
    public GameView(String[] players) {
        loadCustomFont();
        createAndShowGUI(players);
    }

    /**
     * Load the custom font for the game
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

    /**
     * Create and display the main game UI
     */
    private void createAndShowGUI(String[] players) {
        frame = new JFrame("Meowstery Game");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1500, 900);
        frame.setLocationRelativeTo(null);
        frame.setResizable(false); // Prevent resizing

        JPanel mainPanel = new JPanel(new BorderLayout(20, 20));
        mainPanel.setBackground(Color.WHITE);
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 40, 20, 40));

        // Initialize components
        roundInfoPanel = new RoundInfoPanel(customFont);
        livesPanel = new LivesIndicatorPanel(customFont);
        playerScoresPanel = new PlayerScoresPanel(players, customFont);
        wordDisplayPanel = new WordDisplayPanel(customFont);
        keyboardPanel = new KeyboardPanel(customFont);

        // Initialize overlay panel for notifications
        overlayPanel = new GameOverlayPanel();
        frame.getLayeredPane().add(overlayPanel, JLayeredPane.POPUP_LAYER);
        overlayPanel.setBounds(0, 0, 1200, 800);
        overlayPanel.setVisible(false);

        // Create a panel for top information (round and lives)
        JPanel topPanel = new JPanel(new BorderLayout(20, 0));
        topPanel.setBackground(Color.WHITE);
        topPanel.add(roundInfoPanel, BorderLayout.CENTER);
        topPanel.add(livesPanel, BorderLayout.EAST);

        // Create center panel for word display
        JPanel wordPanelContainer = new JPanel(new BorderLayout());
        wordPanelContainer.setBackground(Color.WHITE);

        // Add vertical space above and below the word panel
        wordPanelContainer.add(Box.createVerticalStrut(100), BorderLayout.NORTH);
        wordPanelContainer.add(wordDisplayPanel, BorderLayout.CENTER);
        wordPanelContainer.add(Box.createVerticalStrut(140), BorderLayout.SOUTH);


        // Bottom panel - Keyboard with fixed layout
        keyboardPanel = new KeyboardPanel(customFont); // Use the dedicated KeyboardPanel class
        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.setBackground(Color.WHITE);
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 0));
        bottomPanel.add(keyboardPanel, BorderLayout.CENTER);

        mainPanel.add(bottomPanel, BorderLayout.SOUTH);
        mainPanel.add(topPanel, BorderLayout.NORTH);
        mainPanel.add(playerScoresPanel, BorderLayout.WEST);
        mainPanel.add(wordPanelContainer, BorderLayout.CENTER);

        frame.setContentPane(mainPanel);
        frame.setVisible(true);
    }
    /**
     * Update the timer display
     */
    private void updateTimer() {
        timeRemaining--;
        roundInfoPanel.updateTimer(timeRemaining);

        if (timeRemaining <= 0) {
            gameTimer.stop();
            // Handle round end due to time expiration
        }
    }

    /**
     * Set the word length and initialize the word display
     */
    public void setWordLength(int length) {
        this.wordLength = length;
        wordDisplayPanel.setWordLength(length);
    }

    /**
     * Reveal a specific letter in the word
     */
    public void revealLetter(char letter, int position) {
        wordDisplayPanel.revealLetter(letter, position);

        // Disable the corresponding keyboard button
        keyboardPanel.disableLetterButton(letter, true);
    }

    /**
     * Handle an incorrect letter guess
     */
    public void incorrectGuess(char letter) {
        // Only disable the keyboard button - lives are handled by the controller
        keyboardPanel.disableLetterButton(letter, false);
    }

    /**
     * Set visible state of the frame.
     */
    public void setVisible(boolean visible) {
        frame.setVisible(visible);
    }

    /**
     * Dispose of the frame
     */
    public void dispose() {
        frame.dispose();
    }

    /**
     * Add a listener for letter button clicks
     */
    public void addLetterButtonListener(ActionListener listener) {
        this.letterButtonListener = listener;
        if (keyboardPanel != null) {
            keyboardPanel.setLetterButtonListener(listener);
        }
    }

    /**
     * Add a listener for the back button
     */
    public void addBackButtonListener(ActionListener listener) {
        this.backButtonListener = listener;
    }

    /**
     * Update guessed letters in the view
     */
    public void updateGuessedLetters(Set<Character> guessedLetters) {
        if (keyboardPanel != null) {
            keyboardPanel.updateGuessedLetters(guessedLetters, null);
        }
    }

    /**
     * Reset the keyboard buttons to their initial state
     */
    public void resetKeyboard() {
        if (keyboardPanel != null) {
            keyboardPanel.reset();
        }
        forceFullRepaint();
    }

    /**
     * Update the time display
     */
    public void updateTimeLeft(int timeLeft) {
        this.timeRemaining = timeLeft;
        if (roundInfoPanel != null) {
            roundInfoPanel.updateTimer(timeLeft);
        }
    }

    /**
     * Add a listener for when the game over dialog is closed
     */
    public void addGameOverDialogListener(Runnable listener) {
        this.gameOverDialogListener = listener;
    }

    /**
     * Show game over dialog
     */
    public void showGameOverDialog(boolean isWinner) {
        // Stop the game timer if it's running
        if (gameTimer != null && gameTimer.isRunning()) {
            gameTimer.stop();
        }

        // Disable the keyboard
        disableKeyboard();

        // Disable all game components
        if (keyboardPanel != null) {
            keyboardPanel.disableAllButtons();
        }
        if (wordDisplayPanel != null) {
            wordDisplayPanel.setEnabled(false);
        }
        if (roundInfoPanel != null) {
            roundInfoPanel.setEnabled(false);
        }

        // Create a custom panel for the dialog
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Add message with appropriate styling
        String message = isWinner ? 
            "Congratulations! You won the game!" : 
            "Game Over! Another player has won the game!";
        String title = isWinner ? "Victory!" : "Game Over";

        JLabel messageLabel = new JLabel(message);
        messageLabel.setFont(customFont.deriveFont(Font.BOLD, 24f));
        messageLabel.setHorizontalAlignment(SwingConstants.CENTER);
        messageLabel.setForeground(isWinner ? new Color(0, 150, 0) : new Color(200, 0, 0));
        panel.add(messageLabel, BorderLayout.CENTER);

        // Show the dialog
        SwingUtilities.invokeLater(() -> {
            JOptionPane.showMessageDialog(frame, panel, title, JOptionPane.INFORMATION_MESSAGE);
            
            // Call the listener after dialog is closed
            if (gameOverDialogListener != null) {
                gameOverDialogListener.run();
            }
        });

        // Force a full repaint of the view
        forceFullRepaint();
    }

    /**
     * Handle game end notification from another player winning
     */
    public void handleGameEndNotification(String winnerName) {
        // Stop the game timer if it's running
        if (gameTimer != null && gameTimer.isRunning()) {
            gameTimer.stop();
        }

        // Disable the keyboard
        disableKeyboard();

        // Disable all game components
        if (keyboardPanel != null) {
            keyboardPanel.disableAllButtons();
        }
        if (wordDisplayPanel != null) {
            wordDisplayPanel.setEnabled(false);
        }
        if (roundInfoPanel != null) {
            roundInfoPanel.setEnabled(false);
        }

        // Create a custom panel for the notification
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Add message with appropriate styling
        JLabel messageLabel = new JLabel("Game Over! Player " + winnerName + " has won the game!");
        messageLabel.setFont(customFont.deriveFont(Font.BOLD, 24f));
        messageLabel.setHorizontalAlignment(SwingConstants.CENTER);
        messageLabel.setForeground(new Color(200, 0, 0));
        panel.add(messageLabel, BorderLayout.CENTER);

        // Show the dialog
        JOptionPane.showMessageDialog(frame, panel, "Game Over", JOptionPane.INFORMATION_MESSAGE);

        // Update status message
        updateStatus("Game Over! Player " + winnerName + " has won the game!");

        // Force a full repaint of the view
        forceFullRepaint();
    }

    /**
     * Start a new round
     */
    public void startRound(int roundNumber, int wordLength, int roundDuration) {
        this.currentRound = roundNumber;
        this.timeRemaining = roundDuration;
        // Do not set livesRemaining directly; always use updateGuessesLeft
        // Update round info
        roundInfoPanel.updateRound(roundNumber);
        roundInfoPanel.resetTimer(timeRemaining);
        // Reset lives
        livesPanel.reset();
        // The controller should call updateGuessesLeft with the correct value

        // Reset keyboard
        resetKeyboard();

        // Ensure wordDisplayPanel is initialized
        if (wordDisplayPanel == null) {
            wordDisplayPanel = new WordDisplayPanel(customFont);
            // Add to the appropriate panel in the UI
            Container contentPane = frame.getContentPane();
            if (contentPane instanceof JPanel) {
                JPanel mainPanel = (JPanel) contentPane;
                Component[] components = mainPanel.getComponents();
                for (Component comp : components) {
                    if (comp instanceof JPanel && "wordPanelContainer".equals(comp.getName())) {
                        ((JPanel) comp).add(wordDisplayPanel, BorderLayout.CENTER);
                        break;
                    }
                }
            }
        }

        // Set up word display
        setWordLength(wordLength);

        // Start timer - stop it first to avoid issues if already running
        if (gameTimer.isRunning()) {
            gameTimer.stop();
        }
        gameTimer.start();
    }

    /**
     * Update a player's score
     */
    public void updateScore(String playerName, int newScore) {
        if (playerScoresPanel != null) {
            playerScoresPanel.updateScore(playerName, newScore);
        }
    }

    /**
     * Update the word display with the current masked word
     */
    public void updateWordDisplay(String maskedWord) {
        if (wordDisplayPanel != null) {
            wordDisplayPanel.updateWordDisplay(maskedWord);
        }
    }

    /**
     * Update the guesses left display
     */
    public void updateGuessesLeft(int guessesLeft) {
        this.livesRemaining = guessesLeft;
        if (livesPanel != null) {
            livesPanel.updateLives(guessesLeft);
        }
    }

    /**
     * Update the status message
     */
    public void updateStatus(String message) {
        // Create a status panel if it doesn't exist
        Container contentPane = frame.getContentPane();
        if (contentPane instanceof JPanel) {
            JPanel mainPanel = (JPanel) contentPane;

            // Check if status panel exists at the bottom
            Component[] components = mainPanel.getComponents();
            JPanel statusPanel = null;

            for (Component comp : components) {
                if (comp instanceof JPanel && comp.getName() != null && comp.getName().equals("statusPanel")) {
                    statusPanel = (JPanel) comp;
                    break;
                }
            }

            if (statusPanel == null) {
                // Create a new status panel
                statusPanel = new JPanel(new BorderLayout());
                statusPanel.setName("statusPanel");
                statusPanel.setBackground(Color.WHITE);
                statusPanel.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));

                JLabel statusLabel = new JLabel(message);
                statusLabel.setFont(customFont != null ? customFont.deriveFont(Font.PLAIN, 16f)
                        : new Font("SansSerif", Font.PLAIN, 16));
                statusLabel.setHorizontalAlignment(SwingConstants.CENTER);
                statusPanel.add(statusLabel, BorderLayout.CENTER);

                mainPanel.add(statusPanel, BorderLayout.SOUTH);
            } else {
                // Update existing status label
                JLabel statusLabel = (JLabel) statusPanel.getComponent(0);
                statusLabel.setText(message);
            }

            mainPanel.revalidate();
            mainPanel.repaint();
        }
    }

    /**
     * Disable all keyboard buttons
     */
    public void disableKeyboard() {
        if (keyboardPanel != null) {
            keyboardPanel.disableAllButtons();
        }
    }

    /**
     * Show an overlay panel in the center of the view
     */
    public void showOverlayPanel(JPanel customPanel) {
        // Create a glass pane for the overlay
        JPanel glassPane = new JPanel(new GridBagLayout());
        glassPane.setOpaque(true);
        glassPane.setBackground(new Color(255, 255, 255, 240)); // Semi-transparent white

        // Add the overlay panel to the glass pane
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1.0;
        gbc.weighty = 1.0;
        gbc.fill = GridBagConstraints.NONE;
        gbc.anchor = GridBagConstraints.CENTER;

        // Add a border to the custom panel if it doesn't have one
        if (customPanel.getBorder() == null) {
            customPanel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Color.BLACK, 3),
                    BorderFactory.createEmptyBorder(20, 30, 20, 30)));
        }

        glassPane.add(customPanel, gbc);

        // Store the original glass pane
        originalGlassPane = frame.getGlassPane();

        // Set and show the new glass pane
        frame.setGlassPane(glassPane);
        glassPane.setVisible(true);
    }

    /**
     * Hide the overlay panel and restore the original glass pane
     */
    public void hideOverlayPanel() {
        if (originalGlassPane != null) {
            frame.setGlassPane(originalGlassPane);
            originalGlassPane.setVisible(false);
        }

        // Always set a new, empty, invisible glass pane as a failsafe
        JPanel emptyPane = new JPanel();
        emptyPane.setOpaque(false);
        frame.setGlassPane(emptyPane);
        emptyPane.setVisible(false);

        // Force full frame repaint
        SwingUtilities.invokeLater(() -> {
            frame.invalidate();
            frame.validate();
            frame.repaint();
            forceFullRepaint();
        });
    }

    /**
     * Disable a specific letter button
     *
     * @param letter The letter to disable
     * @param isCorrect Whether the letter is a correct guess
     */
    public void disableLetterButton(char letter, boolean isCorrect) {
        if (keyboardPanel != null) {
            keyboardPanel.disableLetterButton(letter, isCorrect);
        }
    }

    /**
     * Show an error dialog with options to retry or return to menu
     *
     * @param title The dialog title
     * @param message The error message to display
     * @param onConfirm Runnable to execute when user confirms
     */
    public void showErrorDialog(String title, String message, Runnable onConfirm) {
        int result = JOptionPane.showConfirmDialog(
                frame,
                message,
                title,
                JOptionPane.YES_NO_OPTION,
                JOptionPane.ERROR_MESSAGE
        );

        // Hide any existing overlay
        hideOverlayPanel();

        // Reset keyboard if needed
        resetKeyboard();

        // Force repaint
        if (frame != null) {
            frame.revalidate();
            frame.repaint();
        }

        // Execute callback if user confirmed
        if (result == JOptionPane.YES_OPTION && onConfirm != null) {
            onConfirm.run();
        }
    }

    /**
     * Show the round results and transition to the next round
     *
     * @param won Whether the player won the round
     * @param actualWord The actual word that was being guessed
     * @param onTransitionComplete Callback to execute when transition is complete
     */
    public void showRoundResults(boolean won, String actualWord, Runnable onTransitionComplete) {
        // Create round results panel
        JPanel resultsPanel = new JPanel();
        resultsPanel.setLayout(new BoxLayout(resultsPanel, BoxLayout.Y_AXIS));
        resultsPanel.setBackground(Color.WHITE);

        // Add result message
        String resultMessage = won ? "Round Won!" : "Round Lost!";
        JLabel resultLabel = new JLabel(resultMessage);
        resultLabel.setFont(customFont.deriveFont(Font.BOLD, 28f));
        resultLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        resultLabel.setForeground(won ? new Color(0, 128, 0) : new Color(178, 34, 34));

        // Add word reveal
        JLabel wordLabel = new JLabel("The word was: " + actualWord);
        wordLabel.setFont(customFont.deriveFont(Font.PLAIN, 20f));
        wordLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Add next round message
        JLabel nextRoundLabel = new JLabel("Next round starting in " + ROUND_TRANSITION_SECONDS + " seconds...");
        nextRoundLabel.setFont(customFont.deriveFont(Font.PLAIN, 18f));
        nextRoundLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Add components to panel with spacing
        resultsPanel.add(Box.createVerticalStrut(10));
        resultsPanel.add(resultLabel);
        resultsPanel.add(Box.createVerticalStrut(20));
        resultsPanel.add(wordLabel);
        resultsPanel.add(Box.createVerticalStrut(30));
        resultsPanel.add(nextRoundLabel);
        resultsPanel.add(Box.createVerticalStrut(10));

        // Show overlay
        showOverlayPanel(resultsPanel);

        // Start countdown timer
        final int[] secondsLeft = {ROUND_TRANSITION_SECONDS};
        Timer countdownTimer = new Timer(1000, e -> {
            secondsLeft[0]--;
            nextRoundLabel.setText("Next round starting in " + secondsLeft[0] + " seconds...");
            if (secondsLeft[0] <= 0) {
                ((Timer)e.getSource()).stop();
                hideOverlayPanel();
                // Execute callback when transition is complete
                if (onTransitionComplete != null) {
                    System.out.println("[GameView] Intermission complete, calling onTransitionComplete callback.");
                    SwingUtilities.invokeLater(onTransitionComplete);
                }
            }
        });
        countdownTimer.setInitialDelay(0);
        countdownTimer.start();
    }

    /**
     * Show dialog when player runs out of guesses
     *
     * @param onClose Callback to execute when dialog is closed
     */
    public void showOutOfGuessesDialog(Runnable onClose) {
        SwingUtilities.invokeLater(() -> {
            try {
                JOptionPane.showMessageDialog(frame,
                        "You are out of guesses!\n\n" +
                        "Please wait for other players to either:\n" +
                        "• Guess the word correctly, OR\n" +
                        "• Run out of guesses themselves, OR\n" +
                        "• Wait for the timer to expire\n\n" +
                        "The round will end for everyone when one of these conditions is met.",
                        "Out of Guesses",
                        JOptionPane.INFORMATION_MESSAGE);
                
                // Call the callback when dialog is closed
                if (onClose != null) {
                    onClose.run();
                }
            } catch (Exception ex) {
                System.err.println("[GameView] Error showing out of guesses dialog: " + ex.getMessage());
                // Call callback even if dialog fails
                if (onClose != null) {
                    onClose.run();
                }
            }
        });
    }

    // Helper to force a global repaint
    private void forceFullRepaint() {
        if (frame != null && frame.getContentPane() instanceof JComponent) {
            RepaintManager.currentManager(null).markCompletelyDirty((JComponent) frame.getContentPane());
        }
    }

    public PlayerScoresPanel getPlayerScoresPanel() {
        return playerScoresPanel;
    }
}