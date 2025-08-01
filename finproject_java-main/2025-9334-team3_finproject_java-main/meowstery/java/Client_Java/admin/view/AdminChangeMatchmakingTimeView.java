package Client_Java.admin.view;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import Client_Java.admin.controller.EditTimeController;  // Add this import

public class AdminChangeMatchmakingTimeView {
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

    public static void changeMatchmakingTime() {
        loadCustomFont();
        JFrame matchmakingFrame = new JFrame("Meowstery Change Matchmaking Time Panel");

        // Frame Customization
        matchmakingFrame.setSize(700, 500);
        matchmakingFrame.setLocationRelativeTo(null);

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
        JLabel createPlayerLabel = new JLabel("Matchmaking", SwingConstants.CENTER);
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

        // Matchmaking Label
        gbc.gridx = 0;
        gbc.gridy = 0;
        formPanel.add(new JLabel("Matchmaking Time:"), gbc);

        // Matchmaking Time Field
        gbc.gridx = 1;
        JTextField matchmakingField = new JTextField(String.valueOf(EditTimeController.getMatchmakingTime()));
        matchmakingField.setPreferredSize(new Dimension(300, 40));
        matchmakingField.setFont(new Font("SansSerif", Font.PLAIN, 20));
        AdminCreatePlayerView.createTextFieldRoundedBorder(matchmakingField, 10, Color.WHITE, Color.BLACK);
        formPanel.add(matchmakingField, gbc);

        //Button Panel of Matchmaking Frame
        JPanel buttonPanel = new JPanel();
        buttonPanel.setBackground(Color.WHITE);
        JButton createPlayerButton = new JButton("Save");
        JButton cancelButton = new JButton("Cancel");

        createPlayerButton.setForeground(Color.WHITE); //Button Font Color
        createPlayerButton.setBorder(AdminCreatePlayerView.createButtonRoundedBorder(createPlayerButton, 10, Color.BLACK)); //Customize Rounded Border

        cancelButton.setForeground(Color.BLACK); //Button Font Color
        cancelButton.setBorder(AdminCreatePlayerView.createButtonRoundedBorder(cancelButton, 10, Color.WHITE)); //Customize Rounded Border

        //Add Buttons to Panel
        buttonPanel.add(cancelButton);
        buttonPanel.add(createPlayerButton);

        //Button Functions
        cancelButton.addActionListener(e -> matchmakingFrame.dispose()); //Close Create Player Frame

        createPlayerButton.addActionListener(e -> {
            try {
                short newTime = Short.parseShort(matchmakingField.getText().trim());
                EditTimeController.updateMatchmakingTime(newTime);
                JOptionPane.showMessageDialog(matchmakingFrame, 
                    "Matchmaking time updated successfully!", 
                    "Success", 
                    JOptionPane.INFORMATION_MESSAGE);
                matchmakingFrame.dispose();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(matchmakingFrame,
                    "Please enter a valid number",
                    "Invalid Input",
                    JOptionPane.ERROR_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(matchmakingFrame,
                    "Error updating matchmaking time: " + ex.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
            }
        });

        // Add Panels to Main Panel
        mainPanel.add(topPanel, BorderLayout.NORTH); // Title at the top
        mainPanel.add(formPanel, BorderLayout.CENTER);
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);

        // Set Main Panel as Content Pane
        matchmakingFrame.setContentPane(mainPanel);
        matchmakingFrame.setVisible(true);
    }
}
