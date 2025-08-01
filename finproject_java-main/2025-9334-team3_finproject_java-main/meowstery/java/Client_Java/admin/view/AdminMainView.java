package Client_Java.admin.view;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.io.File;
import java.io.IOException;
import javax.swing.plaf.basic.BasicButtonUI;

public class AdminMainView {
    private static Font customFont;
    private JFrame frame;

    // Add button fields
    private JButton createPlayerButton;
    private JButton deletePlayerButton;
    private JButton updatePlayerButton;
    private JButton changeMatchmakingTimeButton;
    private JButton changeRoundTimeButton;
    private JButton logoutButton;

    public JFrame getFrame() {
        return frame;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new AdminMainView().createAndShowGUI());
    }

    private void loadCustomFont() {
        try {
            customFont = Font.createFont(Font.TRUETYPE_FONT, new File("meowstery/res/Barriecito-Regular.ttf"))
                    .deriveFont(36f);
            GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
            ge.registerFont(customFont);
        } catch (FontFormatException | IOException e) {
            customFont = new Font("SansSerif", Font.BOLD, 36);
        }
    }

    public void createAndShowGUI() {
        loadCustomFont();
        frame = new JFrame("Meowstery Admin Panel.");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1200, 700);
        frame.setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(Color.WHITE);
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 40, 20, 40));

        // Custom Wavy Title Panel
        JPanel topPanel = new JPanel();
        topPanel.setLayout(new BoxLayout(topPanel, BoxLayout.Y_AXIS));
        topPanel.setBackground(Color.WHITE);
        topPanel.add(Box.createVerticalStrut(15));
        topPanel.add(new WavyTitlePanel());

        // Admin label
        JLabel adminLabel = new JLabel("ADMIN", SwingConstants.CENTER);
        adminLabel.setFont(customFont.deriveFont(Font.PLAIN, 40f));
        adminLabel.setForeground(Color.BLACK);
        adminLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        topPanel.add(adminLabel);
        topPanel.add(Box.createVerticalStrut(30));

        // Buttons panel setup
        JPanel buttonPanel = new JPanel(new GridLayout(2, 3, 20, 20));
        buttonPanel.setBackground(Color.WHITE);
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(0, 50, 0, 50));

        // Create buttons and add to panel
        createPlayerButton = createStyledButton("Create Player");
        deletePlayerButton = createStyledButton("Delete Player");
        updatePlayerButton = createStyledButton("Update Player");
        changeMatchmakingTimeButton = createStyledButton("Change Matchmaking Time");
        changeRoundTimeButton = createStyledButton("Change Round Time");
        logoutButton = createStyledButton("Logout");

        buttonPanel.add(createPlayerButton);
        buttonPanel.add(deletePlayerButton);
        buttonPanel.add(updatePlayerButton);
        buttonPanel.add(changeMatchmakingTimeButton);
        buttonPanel.add(changeRoundTimeButton);
        buttonPanel.add(logoutButton);

        // Footer with cat images
        JPanel footerPanel = new JPanel(new BorderLayout());
        footerPanel.setBackground(Color.WHITE);
        footerPanel.setBorder(BorderFactory.createEmptyBorder(30, 0, 0, 0));

        // Load and resize cat images
        ImageIcon leftCatIcon = loadAndResizeIcon("meowstery/res/images/15.png", 220, 170);
        ImageIcon rightCatIcon = loadAndResizeIcon("meowstery/res/images/16.png", 220, 170);

        JLabel leftCat = new JLabel(leftCatIcon);
        JLabel rightCat = new JLabel(rightCatIcon);

        footerPanel.add(leftCat, BorderLayout.WEST);
        footerPanel.add(rightCat, BorderLayout.EAST);

        mainPanel.add(topPanel, BorderLayout.NORTH);
        mainPanel.add(buttonPanel, BorderLayout.CENTER);
        mainPanel.add(footerPanel, BorderLayout.SOUTH);

        frame.setContentPane(mainPanel);
        frame.setVisible(true);
    }

    private ImageIcon loadAndResizeIcon(String path, int width, int height) {
        ImageIcon icon = new ImageIcon(path);
        Image img = icon.getImage();
        Image resizedImg = img.getScaledInstance(width, height, Image.SCALE_SMOOTH);
        return new ImageIcon(resizedImg);
    }

    private JButton createStyledButton(String text) {
        JButton button = new JButton(text);
        button.setBackground(Color.BLACK);
        button.setForeground(Color.WHITE);
        button.setFont(customFont.deriveFont(Font.BOLD, 26f));
        button.setFocusPainted(false);
        button.setUI(new RoundedButtonUI());
        button.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return button;
    }

    // Custom panel for wavy MEOWSTERY title
    static class WavyTitlePanel extends JPanel {
        private final String title = "MEOWSTERY";
        private final double[] angles = { -15, 10, -8, 18, 0, -10, 12, -5, 15 };
        private final int[] yOffsets = { 10, 0, 18, 5, 20, 8, 15, 0, 12 };

        public WavyTitlePanel() {
            setPreferredSize(new Dimension(800, 80));
            setBackground(Color.WHITE);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Color.BLACK);
            g2.setFont(customFont.deriveFont(Font.BOLD, 60f));

            // Center the title
            int totalWidth = title.length() * 60; // approximate width of all characters
            int startX = (getWidth() - totalWidth) / 2;

            for (int i = 0; i < title.length(); i++) {
                AffineTransform orig = g2.getTransform();
                g2.translate(startX + (i * 60), 50 + yOffsets[i]);
                g2.rotate(Math.toRadians(angles[i]));
                g2.drawString(String.valueOf(title.charAt(i)), 0, 0);
                g2.setTransform(orig);
            }
        }
    }

    // Custom rounded button UI
    static class RoundedButtonUI extends BasicButtonUI {
        @Override
        public void installUI(JComponent c) {
            super.installUI(c);
            c.setOpaque(false);
        }

        @Override
        public void paint(Graphics g, JComponent c) {
            AbstractButton b = (AbstractButton) c;
            paintBackground(g, b, b.getModel().isPressed() ? 2 : 0);
            super.paint(g, c);
        }

        private void paintBackground(Graphics g, JComponent c, int yOffset) {
            Dimension size = c.getSize();
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(c.getBackground());
            g2.fillRoundRect(0, yOffset, size.width, size.height - yOffset, 25, 25);
        }
    }

    // Add public getters for each button
    public JButton getCreatePlayerButton() { return createPlayerButton; }
    public JButton getDeletePlayerButton() { return deletePlayerButton; }
    public JButton getUpdatePlayerButton() { return updatePlayerButton; }
    public JButton getChangeMatchmakingTimeButton() { return changeMatchmakingTimeButton; }
    public JButton getChangeRoundTimeButton() { return changeRoundTimeButton; }
    public JButton getLogoutButton() { return logoutButton; }
}