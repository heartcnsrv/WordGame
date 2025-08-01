package Client_Java.admin.view;

import javax.swing.*;
import javax.swing.border.Border;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.io.IOException;

import Client_Java.admin.controller.CreatePlayerController;

public class AdminCreatePlayerView {
    private static Font customFont;

    private static void loadCustomFont() {
        try {
            customFont = Font.createFont(Font.TRUETYPE_FONT, new File("2025-9334-team3_finproject_java-main/meowstery/res/Barriecito-Regular.ttf")).deriveFont(36f);
            GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
            ge.registerFont(customFont);
        } catch (FontFormatException | IOException e) {
            customFont = new Font("SansSerif", Font.BOLD, 36);
        }
    }

    public static void createPlayer() {
        loadCustomFont();
        JFrame createPlayerFrame = new JFrame("Meowstery Create Player Panel");

        // Frame Customization
        createPlayerFrame.setSize(700, 500);
        createPlayerFrame.setLocationRelativeTo(null);

        // Main Panel with BorderLayout
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(Color.WHITE);
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 40, 20, 40));

        // Top Panel for Title
        JPanel topPanel = new JPanel();
        topPanel.setLayout(new BoxLayout(topPanel, BoxLayout.Y_AXIS));
        topPanel.setBackground(Color.WHITE);
        topPanel.add(Box.createVerticalStrut(15));
        topPanel.add(new AdminMainView.WavyTitlePanel()); // Use WavyTitlePanel from AdminMainView

        // Create Player Label
        JLabel createPlayerLabel = new JLabel("Create Player", SwingConstants.CENTER);
        createPlayerLabel.setFont(customFont.deriveFont(Font.PLAIN, 40f));
        createPlayerLabel.setForeground(Color.BLACK);
        createPlayerLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        topPanel.add(createPlayerLabel); // Add label to the top panel
        topPanel.add(Box.createVerticalStrut(30));

        // Form Panel for Text Fields
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBackground(Color.WHITE);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(10, 20, 10, 20);

        // Username Label
        gbc.gridx = 0;
        gbc.gridy = 0;
        formPanel.add(new JLabel("Username:"), gbc);

        // Username Field
        gbc.gridx = 1;
        JTextField usernameField = new JTextField();
        usernameField.setPreferredSize(new Dimension(300, 40));
        usernameField.setFont(new Font("SansSerif", Font.PLAIN, 20));
        createTextFieldRoundedBorder(usernameField, 10, Color.WHITE, Color.BLACK);
        formPanel.add(usernameField, gbc);

        // Password Label
        gbc.gridx = 0;
        gbc.gridy = 1;
        formPanel.add(new JLabel("Password:"), gbc);

        // Password Field
        gbc.gridx = 1;
        JPasswordField passwordField = new JPasswordField();
        passwordField.setPreferredSize(new Dimension(300, 40));
        passwordField.setFont(new Font("SansSerif", Font.PLAIN, 20));
        createTextFieldRoundedBorder(passwordField, 10, Color.WHITE, Color.BLACK);
        formPanel.add(passwordField, gbc);

        //Button Panel of Register Frame
        JPanel buttonPanel = new JPanel();
        buttonPanel.setBackground(Color.WHITE);
        JButton createPlayerButton = new JButton("Create Player");
        JButton cancelButton = new JButton("Cancel");

        createPlayerButton.setForeground(Color.WHITE); //Button Font Color
        createPlayerButton.setBorder(createButtonRoundedBorder(createPlayerButton, 10, Color.BLACK)); //Customize Rounded Border

        cancelButton.setForeground(Color.BLACK); //Button Font Color
        cancelButton.setBorder(createButtonRoundedBorder(cancelButton, 10, Color.WHITE)); //Customize Rounded Border

        //Add Buttons to Panel
        buttonPanel.add(cancelButton);
        buttonPanel.add(createPlayerButton);

        //Button Functions
        cancelButton.addActionListener(e -> createPlayerFrame.dispose()); //Close Create Player Frame

        // Create a controller and connect it to the button
        CreatePlayerController controller = new CreatePlayerController(usernameField, passwordField);
        controller.addCreatePlayerButtonListener(createPlayerButton);

        // Add Panels to Main Panel
        mainPanel.add(topPanel, BorderLayout.NORTH); // Title at the top
        mainPanel.add(formPanel, BorderLayout.CENTER);
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);

        // Set Main Panel as Content Pane
        createPlayerFrame.setContentPane(mainPanel);
        createPlayerFrame.setVisible(true);
    }

    //CUSTOMIZE BUTTONS AND TEXT FIELD WITH ROUNDED CORNERS
    public static void createTextFieldRoundedBorder(JTextField textField, int radius, Color bgColor, Color borderColor) {
        textField.setOpaque(false);
        textField.setBackground(bgColor);

        textField.setBorder(new Border() {
            @Override
            public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(borderColor);
                g2.draw(new RoundRectangle2D.Float(x, y, width - 1, height - 1, radius, radius));
            }

            @Override
            public Insets getBorderInsets(Component c) {
                return new Insets(6, 10, 6, 10);
            }

            @Override
            public boolean isBorderOpaque() {
                return false;
            }
        });

        if (!(textField instanceof JPasswordField)) {
            textField.setUI(new javax.swing.plaf.basic.BasicTextFieldUI() {
                @Override
                protected void paintSafely(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(bgColor);
                    g2.fillRoundRect(0, 0, textField.getWidth(), textField.getHeight(), radius, radius);
                    g2.dispose();
                    super.paintSafely(g);
                }
            });
        }
    }

    public static Border createButtonRoundedBorder(JButton button, int radius, Color backgroundColor) {
        button.setBackground(backgroundColor);

        Border border = new Border() {
            @Override
            public void paintBorder(java.awt.Component c, java.awt.Graphics g, int x, int y, int width, int height) {
                Graphics2D graphics2D = (Graphics2D) g;
                graphics2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                graphics2D.setColor(backgroundColor);
                graphics2D.draw(new RoundRectangle2D.Float(x, y, width - 1, height - 1, radius, radius)); //Creates a round rectangle border
            }

            @Override
            public Insets getBorderInsets(Component c) {
                return new Insets(10, 20, 10, 20); //Padding around button
            }

            @Override
            public boolean isBorderOpaque() {
                return true;
            }
        };
        button.setOpaque(true);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setBorder(border);

        //Button Color Follows the Shape of the Button Border
        button.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
            @Override
            public void paint(Graphics g, JComponent c) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                g2d.setColor(button.getBackground());
                g2d.fillRoundRect(0, 0, c.getWidth(), c.getHeight(), radius, radius);

                super.paint(g2d, c);
                g2d.dispose();
            }
        });

        return border;
    }
}
