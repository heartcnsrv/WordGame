package Client_Java.admin.view;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import Client_Java.admin.controller.EditTimeController;  // Add this import

public class AdminChangeRoundTimeView {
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

    public static void changeRoundTime() {
        loadCustomFont();
        JFrame roundFrame = new JFrame("Meowstery Change Round Time Panel");

        // Frame Customization
        roundFrame.setSize(700, 500);
        roundFrame.setLocationRelativeTo(null);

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

        // Round Label
        JLabel roundLabel = new JLabel("Round Time", SwingConstants.CENTER);
        roundLabel.setFont(customFont.deriveFont(Font.PLAIN, 40f));
        roundLabel.setForeground(Color.BLACK);
        roundLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        topPanel.add(roundLabel); // Add label to the top panel
        topPanel.add(Box.createVerticalStrut(30));

        // Form Panel for Text Fields
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBackground(Color.WHITE);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(10, 20, 10, 20);

        // Round Label
        gbc.gridx = 0;
        gbc.gridy = 0;
        formPanel.add(new JLabel("Round Time:"), gbc);

        // Round Field
        gbc.gridx = 1;
        JTextField roundField = new JTextField(String.valueOf(EditTimeController.getRoundTime()));
        roundField.setPreferredSize(new Dimension(300, 40));
        roundField.setFont(new Font("SansSerif", Font.PLAIN, 20));
        AdminCreatePlayerView.createTextFieldRoundedBorder(roundField, 10, Color.WHITE, Color.BLACK);
        formPanel.add(roundField, gbc);
        // Removed the duplicate line that was adding roundField twice

        //Button Panel of Round Frame
        JPanel buttonPanel = new JPanel();
        buttonPanel.setBackground(Color.WHITE);
        JButton saveButton = new JButton("Save");
        JButton cancelButton = new JButton("Cancel");

        saveButton.setForeground(Color.WHITE); //Button Font Color
        saveButton.setBorder(AdminCreatePlayerView.createButtonRoundedBorder(saveButton, 10, Color.BLACK)); //Customize Rounded Border

        cancelButton.setForeground(Color.BLACK); //Button Font Color
        cancelButton.setBorder(AdminCreatePlayerView.createButtonRoundedBorder(cancelButton, 10, Color.WHITE)); //Customize Rounded Border

        //Add Buttons to Panel
        buttonPanel.add(cancelButton);
        buttonPanel.add(saveButton);

        //Button Functions
        cancelButton.addActionListener(e -> roundFrame.dispose()); //Close Create Player Frame

        saveButton.addActionListener(e -> {
            try {
                short newTime = Short.parseShort(roundField.getText().trim());
                EditTimeController.updateRoundTime(newTime);
                JOptionPane.showMessageDialog(roundFrame, 
                    "Round time updated successfully!", 
                    "Success", 
                    JOptionPane.INFORMATION_MESSAGE);
                roundFrame.dispose();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(roundFrame,
                    "Please enter a valid number",
                    "Invalid Input",
                    JOptionPane.ERROR_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(roundFrame,
                    "Error updating round time: " + ex.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
            }
        });

        // Add Panels to Main Panel
        mainPanel.add(topPanel, BorderLayout.NORTH); // Title at the top
        mainPanel.add(formPanel, BorderLayout.CENTER);
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);

        // Set Main Panel as Content Pane
        roundFrame.setContentPane(mainPanel);
        roundFrame.setVisible(true);
    }
}
