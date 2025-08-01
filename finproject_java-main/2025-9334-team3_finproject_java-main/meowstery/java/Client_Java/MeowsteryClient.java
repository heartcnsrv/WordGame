package Client_Java;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionListener;
import java.io.InputStream;
import java.io.File;

import Client_Java.admin.controller.AdminLoginController;
import Server_Java.CORBA.PlayerCORBA;
import Server_Java.CORBA.AdminCORBA;
import Client_Java.player.controller.UserLoginController;

public class MeowsteryClient extends JFrame {
    private static PlayerCORBA PlayerCORBA;
    private final JTextField ipField;
    private final JButton connectButton;
    private JPanel mainPanel;
    public JButton adminLoginButton;
    public JButton playerLoginButton;

    // UI Constants
    private static final Color BACKGROUND_COLOR = Color.WHITE;
    private static final Color TEXT_COLOR = Color.BLACK;
    private static final Color BUTTON_COLOR = Color.BLACK;
    private static final Color BUTTON_TEXT_COLOR = Color.WHITE;
    private static final int CORNER_RADIUS = 15;
    private static final Font BUTTON_FONT = new Font("Barriecito", Font.BOLD, 18);
    private static final Font FIELD_FONT = new Font("Barriecito", Font.PLAIN, 16);
    private static final int BUTTON_HEIGHT = 45;
    private static final int FIELD_HEIGHT = 40;

    private ImageIcon loadImage(String path) {
        try {
            File imageFile = new File("meowstery/res/images/" + path);
            if (imageFile.exists()) {
                ImageIcon icon = new ImageIcon(imageFile.getAbsolutePath());
                // Scale the image to a larger size while maintaining aspect ratio
                Image img = icon.getImage();
                Image scaledImg = img.getScaledInstance(400, -1, Image.SCALE_SMOOTH);
                return new ImageIcon(scaledImg);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    public MeowsteryClient() {
        setTitle("MeowsteryClient");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(500, 450);
        setLocationRelativeTo(null);
        setBackground(BACKGROUND_COLOR);

        // Main panel with padding and custom background
        mainPanel = new JPanel(new GridBagLayout());
        mainPanel.setBackground(BACKGROUND_COLOR);
        mainPanel.setBorder(new EmptyBorder(30, 30, 30, 30));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(15, 15, 15, 15);

        // Title Image
        JLabel titleImage = new JLabel(loadImage("title.png"));
        titleImage.setHorizontalAlignment(SwingConstants.CENTER);
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        mainPanel.add(titleImage, gbc);

        // Label for IP
        JLabel ipLabel = new JLabel("Server IP:");
        ipLabel.setFont(FIELD_FONT);
        ipLabel.setForeground(TEXT_COLOR);
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.gridwidth = 1;
        mainPanel.add(ipLabel, gbc);

        // Text field for IP input
        ipField = new JTextField();
        ipField.setFont(FIELD_FONT);
        ipField.setPreferredSize(new Dimension(300, FIELD_HEIGHT));
        ipField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(TEXT_COLOR, 2),
                BorderFactory.createEmptyBorder(5, 10, 5, 10)
        ));
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        mainPanel.add(ipField, gbc);

        // Connect button
        connectButton = createStyledButton("Connect");
        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 2;
        gbc.weightx = 0;
        mainPanel.add(connectButton, gbc);

        add(mainPanel);
    }

    private JButton createStyledButton(String text) {
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(BUTTON_COLOR);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), CORNER_RADIUS, CORNER_RADIUS);
                g2.setColor(BUTTON_TEXT_COLOR);
                FontMetrics fm = g2.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(getText())) / 2;
                int y = ((getHeight() - fm.getHeight()) / 2) + fm.getAscent();
                g2.drawString(getText(), x, y);
                g2.dispose();
            }
        };
        button.setFont(BUTTON_FONT);
        button.setForeground(BUTTON_TEXT_COLOR);
        button.setBackground(BUTTON_COLOR);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setContentAreaFilled(false);
        button.setPreferredSize(new Dimension(200, BUTTON_HEIGHT));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));

        // Add hover effect
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                button.setBackground(new Color(50, 50, 50));
            }

            public void mouseExited(java.awt.event.MouseEvent evt) {
                button.setBackground(BUTTON_COLOR);
            }
        });

        return button;
    }

    public void showLoginButtons() {
        mainPanel.removeAll();
        mainPanel.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(15, 15, 15, 15);
        gbc.gridwidth = 2;

        // Title Image
        JLabel titleImage = new JLabel(loadImage("title.png"));
        titleImage.setHorizontalAlignment(SwingConstants.CENTER);
        gbc.gridy = 0;
        mainPanel.add(titleImage, gbc);

        // Admin Login Button
        adminLoginButton = createStyledButton("Admin Login");
        gbc.gridy = 1;
        mainPanel.add(adminLoginButton, gbc);

        // Player Login Button
        playerLoginButton = createStyledButton("Player Login");
        gbc.gridy = 2;
        mainPanel.add(playerLoginButton, gbc);

        mainPanel.revalidate();
        mainPanel.repaint();
    }

    public void showConnectScreen() {
    }

    /**
     * Returns the IP entered by the user.
     */
    public String getServerIp() {
        return ipField.getText().trim();
    }

    /**
     * Allows external code to listen for Connect button clicks.
     */
    public void addConnectListener(ActionListener listener) {
        connectButton.addActionListener(listener);
    }

    /**
     * Registers the Barriecito font and applies it as the default UI font.
     */
    private static void registerBarriecito() {
        try (InputStream is = MeowsteryClient.class
                .getClassLoader()
                .getResourceAsStream("Barriecito-Regular.ttf")) {
            Font f = Font.createFont(Font.TRUETYPE_FONT, is);
            GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(f);
            f = f.deriveFont(14f);

            UIDefaults ui = UIManager.getLookAndFeelDefaults();
            for (Object key : ui.keySet()) {
                if (key.toString().toLowerCase().endsWith(".font")) {
                    UIManager.put(key, f);
                }
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    public static void main(String[] args) {
        // Register and apply Barriecito font across UI
        registerBarriecito();

        // Launch the Swing UI
        SwingUtilities.invokeLater(() -> {
            MeowsteryClient client = new MeowsteryClient();
            client.setVisible(true);

            client.addConnectListener(e -> {
                String ip = client.getServerIp();
                try {
                    // Update CORBA connection parameters with the new IP
                    String[] newOrbArgs = {
                            "-ORBInitialHost", ip,
                            "-ORBInitialPort", "1050"  // Make sure this matches your server port
                    };

                    // Reinitialize CORBA connections with new IP
                    AdminCORBA.getInstance(newOrbArgs);
                    PlayerCORBA.getInstance(newOrbArgs);

                    // Show success message and switch to login buttons
                    JOptionPane.showMessageDialog(client, "Successfully connected to " + ip);
                    client.showLoginButtons();

                    // Add action listeners for login buttons
                    client.adminLoginButton.addActionListener(ae -> {
                        AdminLoginController adminLogin = new AdminLoginController(newOrbArgs);
                        client.dispose();
                        adminLogin.showLogin();
                    });

                    client.playerLoginButton.addActionListener(ae -> {
                        UserLoginController playerLogin = new UserLoginController(newOrbArgs);
                        client.dispose();
                        playerLogin.showLogin();
                    });

                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(client,
                            "Failed to connect to " + ip + ": " + ex.getMessage(),
                            "Connection Error",
                            JOptionPane.ERROR_MESSAGE);
                }
            });
        });
    }
}
