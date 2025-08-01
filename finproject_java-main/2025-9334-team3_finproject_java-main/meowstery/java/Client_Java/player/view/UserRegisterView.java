package Client_Java.player.view;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.net.URL;

public class UserRegisterView extends JFrame {
    private JTextField usernameField;
    private JPasswordField passwordField;
    private JPasswordField confirmPasswordField;
    private JButton registerButton;
    private JButton backButton;

    public UserRegisterView() {
        setTitle("Meowstery Registration");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1100, 700);
        setLocationRelativeTo(null);
        setResizable(false);

        // Use JSplitPane to divide left graphic and right form
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setDividerLocation(600);
        splitPane.setEnabled(false);

        // Left panel for cat graphic + title
        JPanel leftPanel = new ImagePanel();
        splitPane.setLeftComponent(leftPanel);

        // Right panel for registration form, centered
        JPanel rightContainer = new JPanel(new GridBagLayout());
        rightContainer.setBackground(Color.WHITE);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Title for registration form
        JLabel registerTitle = new JLabel("Create New Account", SwingConstants.CENTER);
        registerTitle.setFont(new Font("Arial", Font.BOLD, 24));
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 10, 30, 10);
        rightContainer.add(registerTitle, gbc);
        
        // Reset insets for form fields
        gbc.insets = new Insets(10, 10, 10, 10);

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

        // Confirm password field
        confirmPasswordField = new JPasswordField(15);
        confirmPasswordField.setBorder(BorderFactory.createTitledBorder("Confirm Password"));
        gbc.gridy = 3;
        rightContainer.add(confirmPasswordField, gbc);

        // Register button
        registerButton = new JButton("Register");
        registerButton.setPreferredSize(new Dimension(120, 35));
        gbc.gridy = 4;
        gbc.anchor = GridBagConstraints.CENTER;
        gbc.insets = new Insets(30, 10, 10, 10);
        rightContainer.add(registerButton, gbc);

        // Add back button in the lower right
        backButton = new JButton("Back to Login");
        backButton.setPreferredSize(new Dimension(120, 30));
        JPanel backButtonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        backButtonPanel.setBackground(Color.WHITE);
        backButtonPanel.add(backButton);

        // Create a container panel for the right side
        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.setBackground(Color.WHITE);
        rightPanel.add(rightContainer, BorderLayout.CENTER);
        rightPanel.add(backButtonPanel, BorderLayout.SOUTH);

        splitPane.setRightComponent(rightPanel);
        getContentPane().add(splitPane);
    }

    private static class ImagePanel extends JPanel {
        private final Image logoImg;
        private final Image catImg;

        public ImagePanel() {
            setBackground(new Color(245, 245, 245));
            setLayout(new BorderLayout());
            // load raw
            logoImg = loadRawImage("images/title.png");
            catImg = loadRawImage("images/cat5.png"); // Using a different cat image for variety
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
            int catW = w * 3 / 4;

            if (logoImg != null) {
                Image scaledLogo = logoImg.getScaledInstance(logoW, -1, Image.SCALE_SMOOTH);
                JLabel logoLabel = new JLabel(new ImageIcon(scaledLogo));
                logoLabel.setHorizontalAlignment(SwingConstants.CENTER);
                logoLabel.setBorder(BorderFactory.createEmptyBorder(20,0,10,0));
                add(logoLabel, BorderLayout.NORTH);
            }

            if (catImg != null) {
                Image scaledCat = catImg.getScaledInstance(catW, -1, Image.SCALE_SMOOTH);
                JLabel catLabel = new JLabel(new ImageIcon(scaledCat));
                catLabel.setHorizontalAlignment(SwingConstants.CENTER);
                add(catLabel, BorderLayout.CENTER);
            }

            revalidate();
            repaint();
        }

        private Image loadRawImage(String resourcePath) {
            URL url = getClass().getClassLoader().getResource(resourcePath);
            if (url != null) return new ImageIcon(url).getImage();
            System.err.println("Image not found on classpath: " + resourcePath);
            return null;
        }
    }

    // Getters for controller access
    public String getUsername() {
        return usernameField.getText().trim();
    }

    public String getPassword() {
        return new String(passwordField.getPassword());
    }
    
    public String getConfirmPassword() {
        return new String(confirmPasswordField.getPassword());
    }

    public JButton getRegisterButton() {
        return registerButton;
    }

    public JButton getBackButton() {
        return backButton;
    }
}