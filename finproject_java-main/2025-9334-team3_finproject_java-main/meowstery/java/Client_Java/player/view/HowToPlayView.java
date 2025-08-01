package Client_Java.player.view;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionListener;
import java.awt.geom.RoundRectangle2D;
import java.io.InputStream;

public class HowToPlayView extends JFrame {
    private Font barriecitoFont;
    private Color backgroundColor = new Color(255, 255, 255); // Warm white background
    private Color accentColor = new Color(50, 50, 50);        // Dark gray for accents
    private String username; // Store the username

    public HowToPlayView(String username) {
        this.username = username; // Store the username
        setTitle("How To Meow");
        setSize(1600, 1000);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setResizable(false);

        // Set layout to null for absolute positioning
        setLayout(null);
        getContentPane().setBackground(backgroundColor);

        // Load and register the Barriecito font
        registerBarriecito();
        loadBarriecitoFont();

        // Title at the top
        JLabel titleLabel = new JLabel("How To Meow");
        titleLabel.setFont(barriecitoFont.deriveFont(Font.BOLD, 90f));
        titleLabel.setForeground(accentColor);
        titleLabel.setBounds(0, 80, 1600, 120);
        titleLabel.setHorizontalAlignment(SwingConstants.CENTER);
        add(titleLabel);

        // Description Panel with rounded corners in the middle of the screen
        JPanel descPanel = new RoundedPanel(30);
        descPanel.setBackground(accentColor);
        descPanel.setLayout(new BorderLayout());
        descPanel.setBounds(400, 250, 800, 450);

        JTextArea descText = new JTextArea();
        descText.setEditable(false);
        descText.setWrapStyleWord(true);
        descText.setLineWrap(true);
        descText.setOpaque(false);
        descText.setFont(barriecitoFont.deriveFont(24f));
        descText.setForeground(Color.WHITE);
        descText.setText("Ready to sharpen your claws and outsmart the other cats? When at least two cats join within 10 seconds, the guessing game begins!\n\n" +
                "A secret word appears and it's your job to sniff it out—one letter at a time.\n\n" +
                "Each wrong guess? That's one of your nine lives gone—well, you only get 5!\n" +
                "And don't nap too long—you've got 30 seconds to crack the code.\n\n" +
                "Guess the word first and you win the round. First kitty to win 3 rounds gets the crown!");
        descText.setMargin(new Insets(30, 40, 30, 40));
        descPanel.add(descText);
        add(descPanel);

        // Meow Button - larger and positioned below the description panel
        JButton meowButton = new RoundedButton("Meow");
        meowButton.setFont(barriecitoFont.deriveFont(32f));
        meowButton.setForeground(Color.WHITE);
        meowButton.setBackground(accentColor);
        meowButton.setFocusPainted(false);
        meowButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        meowButton.setBounds(650, 740, 300, 80);
        meowButton.addActionListener(e -> {
            dispose();
            Client_Java.player.controller.UserMainController mainController = new Client_Java.player.controller.UserMainController(username);
            mainController.showMainView();
        });
        add(meowButton);

        // Cat Images - positioned to the sides for better balance
        try {
            // Left cat
            ImageIcon leftCatIcon = new ImageIcon(getClass().getResource("/images/cat3.png"));
            Image leftCatImage = leftCatIcon.getImage().getScaledInstance(300, 300, Image.SCALE_SMOOTH);
            JLabel leftCatLabel = new JLabel(new ImageIcon(leftCatImage));
            leftCatLabel.setBounds(100, 350, 300, 300);
            add(leftCatLabel);

            // Right cat (using the same image, could be different in a real implementation)
            ImageIcon rightCatIcon = new ImageIcon(getClass().getResource("/images/cat3.png"));
            Image rightCatImage = rightCatIcon.getImage().getScaledInstance(300, 300, Image.SCALE_SMOOTH);
            JLabel rightCatLabel = new JLabel(new ImageIcon(rightCatImage));
            rightCatLabel.setBounds(1200, 350, 300, 300);
            add(rightCatLabel);
        } catch (Exception e) {
            System.err.println("Error loading cat images: " + e.getMessage());
        }

        // Add some paw print decorations
        addPawPrints();
    }

    // Add paw prints as decorative elements
    private void addPawPrints() {
        try {
            ImageIcon pawIcon = new ImageIcon(getClass().getResource("/images/paw__print.png"));
            if (pawIcon.getIconWidth() <= 0) {
                // Fallback if image not found
                return;
            }

            Image pawImage = pawIcon.getImage().getScaledInstance(60, 60, Image.SCALE_SMOOTH);
            ImageIcon scaledPawIcon = new ImageIcon(pawImage);

            // Add paw prints at various positions
            int[][] pawPositions = {
                    {120, 180}, {220, 150}, {1300, 200}, {1400, 160},
                    {200, 850}, {300, 880}, {1300, 850}, {1400, 880}
            };

            for (int[] pos : pawPositions) {
                JLabel pawLabel = new JLabel(scaledPawIcon);
                pawLabel.setBounds(pos[0], pos[1], 60, 60);
                add(pawLabel);
            }
        } catch (Exception e) {
            System.err.println("Error loading paw prints: " + e.getMessage());
        }
    }

    private void loadBarriecitoFont() {
        try {
            InputStream is = getClass().getClassLoader().getResourceAsStream("Barriecito-Regular.ttf");
            barriecitoFont = Font.createFont(Font.TRUETYPE_FONT, is);
            GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
            ge.registerFont(barriecitoFont);
        } catch (Exception e) {
            e.printStackTrace();
            barriecitoFont = new Font("Arial", Font.PLAIN, 12);
        }
    }

    private static void registerBarriecito() {
        try (InputStream is = UserLoginView.class
                .getClassLoader()
                .getResourceAsStream("Barriecito-Regular.ttf")) {
            Font f = Font.createFont(Font.TRUETYPE_FONT, is);
            GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(f);
            f = f.deriveFont(14f);

            UIDefaults ui = UIManager.getLookAndFeelDefaults();
            for (Object key: ui.keySet()) {
                if (key.toString().toLowerCase().endsWith(".font")) {
                    UIManager.put(key, f);
                }
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    // Custom rounded panel class
    private class RoundedPanel extends JPanel {
        private int cornerRadius;

        public RoundedPanel(int radius) {
            super();
            this.cornerRadius = radius;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getBackground());
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), cornerRadius, cornerRadius));
            g2.dispose();
        }
    }

    // Custom rounded button class
    private class RoundedButton extends JButton {
        public RoundedButton(String text) {
            super(text);
            setContentAreaFilled(false);
            setBorderPainted(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Create a gradient for a more appealing button
            GradientPaint gradient = new GradientPaint(
                    0, 0, getBackground().darker(),
                    0, getHeight(), getBackground()
            );
            g2.setPaint(gradient);

            // Draw rounded rectangle
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 25, 25));

            // Draw text
            g2.setColor(getForeground());
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            int x = (getWidth() - fm.stringWidth(getText())) / 2;
            int y = ((getHeight() - fm.getHeight()) / 2) + fm.getAscent();
            g2.drawString(getText(), x, y);
            g2.dispose();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            HowToPlayView view = new HowToPlayView("TestPlayer");
            view.setVisible(true);
        });
    }
}