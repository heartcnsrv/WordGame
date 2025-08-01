package Client_Java.admin.view;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

public class AdminLoginView extends JFrame {
    private JTextField usernameField;
    private JPasswordField passwordField;
    private JButton loginButton;
    private JButton backButton;

    public AdminLoginView() {
        setTitle("Meowstery Admin Login");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1100, 700);
        setLocationRelativeTo(null);
        setResizable(false);

        // Use JSplitPane to divide left graphic and right form
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setDividerLocation(600);
        splitPane.setEnabled(false);

        // Left panel for catmoon graphic + title
        JPanel leftPanel = new ImagePanel();
        splitPane.setLeftComponent(leftPanel);

        // Right panel for login form, centered
        JPanel rightContainer = new JPanel(new GridBagLayout());
        rightContainer.setBackground(Color.WHITE);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Add Admin Login title label
        JLabel titleLabel = new JLabel("Admin Login");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 28));
        titleLabel.setHorizontalAlignment(SwingConstants.CENTER);
        gbc.gridy = 0;
        gbc.gridwidth = 1;
        rightContainer.add(titleLabel, gbc);

        // Username field
        usernameField = new JTextField(15);
        usernameField.setBorder(BorderFactory.createTitledBorder("Username"));
        gbc.gridy = 1;
        rightContainer.add(usernameField, gbc);

        // Password field
        passwordField = new JPasswordField(15);
        passwordField.setBorder(BorderFactory.createTitledBorder("Password"));
        gbc.gridy = 2;
        rightContainer.add(passwordField, gbc);

        // Login button
        loginButton = new JButton("Login");
        loginButton.setPreferredSize(new Dimension(120, 35));
        gbc.gridy = 3;
        gbc.anchor = GridBagConstraints.CENTER;
        rightContainer.add(loginButton, gbc);

        // Add back button in the lower right
        backButton = new JButton("Back");
        backButton.setPreferredSize(new Dimension(80, 30));
        JPanel backButtonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        backButtonPanel.setBackground(Color.WHITE);
        backButtonPanel.add(backButton);

        // Create a container panel for the right side
        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.setBackground(Color.WHITE);
        rightPanel.add(rightContainer, BorderLayout.CENTER);
        rightPanel.add(backButtonPanel, BorderLayout.SOUTH);

        splitPane.setLeftComponent(leftPanel);
        splitPane.setRightComponent(rightPanel);
        getContentPane().add(splitPane);
    }

    private static class ImagePanel extends JPanel {
        private final Image logoImg;
        private final Image catmoonImg;

        public ImagePanel() {
            setBackground(new Color(245, 245, 245));
            setLayout(new BorderLayout());
            // load raw
            logoImg = loadRawImage("images/title.png");
            catmoonImg = loadRawImage("images/catmoon2.png");
            setPreferredSize(new Dimension(600, 0));
            addComponentListener(new ComponentAdapter() {
                @Override
                public void componentResized(ComponentEvent e) {
                    rebuildLabels();
                }
            });
            rebuildLabels();
        }

        private void rebuildLabels() {
            removeAll();
            int w = getWidth() <= 0 ? 600 : getWidth();
            int logoW = 600;
            int catmoonW = w * 3 / 4;

            if (logoImg != null) {
                Image scaledLogo = logoImg.getScaledInstance(logoW, -1, Image.SCALE_SMOOTH);
                JLabel logoLabel = new JLabel(new ImageIcon(scaledLogo));
                logoLabel.setHorizontalAlignment(SwingConstants.CENTER);
                logoLabel.setBorder(BorderFactory.createEmptyBorder(20, 0, 10, 0));
                add(logoLabel, BorderLayout.NORTH);
            }

            if (catmoonImg != null) {
                Image scaledMoon = catmoonImg.getScaledInstance(catmoonW, -1, Image.SCALE_SMOOTH);
                JLabel moonLabel = new JLabel(new ImageIcon(scaledMoon));
                moonLabel.setHorizontalAlignment(SwingConstants.CENTER);
                add(moonLabel, BorderLayout.CENTER);
            }

            revalidate();
            repaint();
        }

        private Image loadRawImage(String resourcePath) {
            java.net.URL url = getClass().getClassLoader().getResource(resourcePath);
            if (url != null)
                return new ImageIcon(url).getImage();
            System.err.println("Image not found on classpath: " + resourcePath);
            return null;
        }
    }

    // getters
    public String getUsername() {
        return usernameField.getText().trim();
    }

    public String getPassword() {
        return new String(passwordField.getPassword());
    }

    public JButton getLoginButton() {
        return loginButton;
    }

    public JButton getBackButton() {
        return backButton;
    }

    // Listener hooks
    public void addLoginButtonListener(ActionListener listener) {
        loginButton.addActionListener(listener);
    }

    public void addBackButtonListener(ActionListener listener) {
        backButton.addActionListener(listener);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new AdminLoginView());
    }
}