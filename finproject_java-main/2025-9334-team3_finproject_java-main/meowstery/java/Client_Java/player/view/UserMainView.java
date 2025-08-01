package Client_Java.player.view;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.io.IOException;

public class UserMainView extends JFrame {
    private static final Color BUTTON_BG = Color.BLACK;
    private static final Color BUTTON_FG = Color.WHITE;
    private static final Font MAIN_FONT = new Font("Barriecito", Font.BOLD, 36);
    private static final Font SUB_FONT = new Font("SansSerif", Font.PLAIN, 14);
    private static final int BUTTON_WIDTH = 350;
    private static final int BUTTON_HEIGHT = 60;
    private static final int BUTTON_RADIUS = 25;
    private String username;
    
    // Buttons for controller access
    private JPanel playButton;
    private JPanel leaderboardsButton;
    private JPanel howToPlayButton;
    private JPanel leaveButton;

    private JLabel usernameLabel;

    public UserMainView(String username) {
        this.username = username;
        setTitle("Meowstery");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1100, 700);
        setLocationRelativeTo(null);
        setResizable(false);

        // Load custom font
        try {
            File fontFile = new File("meowstery/res/Barriecito-Regular.ttf");
            Font customFont = Font.createFont(Font.TRUETYPE_FONT, fontFile);
            GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
            ge.registerFont(customFont);
        } catch (IOException | FontFormatException e) {
            e.printStackTrace();
        }

        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(Color.WHITE);
        setContentPane(content);

        // Left panel with null layout for precise positioning
        JPanel leftPanel = new JPanel(null);
        leftPanel.setOpaque(false);
        leftPanel.setPreferredSize(new Dimension(700, 600));

        // Title image centered at the top and scaled down
        ImageIcon titleIcon = new ImageIcon("meowstery/res/images/title.png");
        int scaledTitleWidth = 500;
        int scaledTitleHeight = (int) ((double) titleIcon.getIconHeight() * scaledTitleWidth / titleIcon.getIconWidth());
        Image scaledTitle = titleIcon.getImage().getScaledInstance(scaledTitleWidth, scaledTitleHeight, Image.SCALE_SMOOTH);
        JLabel titleLabel = new JLabel(new ImageIcon(scaledTitle));
        int titleX = (leftPanel.getPreferredSize().width - scaledTitleWidth) / 2;
        int titleY = 10; // closer to the top
        titleLabel.setBounds(titleX, titleY, scaledTitleWidth, scaledTitleHeight);
        leftPanel.add(titleLabel);

        // Cat image centered directly below the title
        ImageIcon catIcon = new ImageIcon("meowstery/res/images/cat5.png");
        int catWidth = 1050;
        int catHeight = 600;
        Image scaledCat = catIcon.getImage().getScaledInstance(catWidth, catHeight, Image.SCALE_SMOOTH);
        JLabel catLabel = new JLabel(new ImageIcon(scaledCat));
        int catX = (leftPanel.getPreferredSize().width - catWidth) / 2;
        int catY = titleY + scaledTitleHeight - 80;
        catLabel.setBounds(catX, catY, catWidth, catHeight);
        leftPanel.add(catLabel);

        // Right panel for buttons
        JPanel rightPanel = new JPanel();
        rightPanel.setOpaque(false);
        rightPanel.setLayout(null);
        rightPanel.setPreferredSize(new Dimension(450, 600));

        // Username label at top right
        usernameLabel = new JLabel("meow, " + username);
        usernameLabel.setFont(new Font("Barriecito", Font.PLAIN, 18));
        usernameLabel.setBounds(320, 30, 200, 20); // increase width for longer greetings
        rightPanel.add(usernameLabel);

        // Buttons
        playButton = createMenuButton("Meow !", "Play", 80);
        leaderboardsButton = createMenuButton("Meow Meow !", "Leaderboards", 160);
        howToPlayButton = createMenuButton("Meow Meow Meow !", "How To Play", 240);
        leaveButton = createMenuButton("Meow... :(", "Leave....:(", 320);
        
        rightPanel.add(playButton);
        rightPanel.add(leaderboardsButton);
        rightPanel.add(howToPlayButton);
        rightPanel.add(leaveButton);

        content.add(leftPanel, BorderLayout.CENTER);
        content.add(rightPanel, BorderLayout.EAST);
    }

    private JPanel createMenuButton(String main, String sub, int y) {
        JPanel panel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(BUTTON_BG);
                g2.fillRoundRect(0, 0, BUTTON_WIDTH, BUTTON_HEIGHT, BUTTON_RADIUS, BUTTON_RADIUS);
            }
        };
        panel.setLayout(new BorderLayout());
        panel.setBounds(40, y, BUTTON_WIDTH, BUTTON_HEIGHT);
        panel.setOpaque(false);
        
        // Make the panel behave more like a button
        panel.setCursor(new Cursor(Cursor.HAND_CURSOR));
        panel.setFocusable(true);

        JLabel mainLabel = new JLabel(main, SwingConstants.CENTER);
        mainLabel.setFont(new Font("Barriecito", Font.BOLD, 24));
        mainLabel.setForeground(BUTTON_FG);
        JLabel subLabel = new JLabel(sub, SwingConstants.CENTER);
        subLabel.setFont(SUB_FONT);
        subLabel.setForeground(BUTTON_FG);
        JPanel textPanel = new JPanel(new GridLayout(2,1));
        textPanel.setOpaque(false);
        textPanel.add(mainLabel);
        textPanel.add(subLabel);
        panel.add(textPanel, BorderLayout.CENTER);

        return panel;
    }
    
    // Getters for controller access
    public JPanel getPlayButton() {
        return playButton;
    }
    
    public JPanel getLeaderboardsButton() {
        return leaderboardsButton;
    }
    
    public JPanel getHowToPlayButton() {
        return howToPlayButton;
    }
    
    public JPanel getLeaveButton() {
        return leaveButton;
    }

    /**
     * Updates the welcome/username label with a new message
     * @param message the message to display
     */
    public void updateWelcomeLabel(String message) {
        if (usernameLabel != null) {
            usernameLabel.setText(message);
        }
    }
}