package Client_Java.admin.view;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.io.IOException;

import Client_Java.admin.controller.AdminUpdatePlayerController;

public class AdminUpdatePlayerView {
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

    public static JFrame updatePlayer() {
        loadCustomFont();
        JFrame updatePlayerFrame = new JFrame("Meowstery Update Player Panel");

        // Frame Customization
        updatePlayerFrame.setSize(800, 500);
        updatePlayerFrame.setLocationRelativeTo(null);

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

        // Update Player Label
        JLabel updatePlayerLabel = new JLabel("Update Player", SwingConstants.CENTER);
        updatePlayerLabel.setFont(customFont.deriveFont(Font.PLAIN, 40f));
        updatePlayerLabel.setForeground(Color.BLACK);
        updatePlayerLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        topPanel.add(updatePlayerLabel); // Add label to the top panel
        topPanel.add(Box.createVerticalStrut(30));

        // Set up table with column headers but no data
        String[] columnNames = {"Player ID", "Username", "Password"};
        DefaultTableModel tableModel = new DefaultTableModel(columnNames, 0); // Create empty table model

        // Player Table Customization
        JTable playerTable = new JTable(tableModel);
        playerTable.setFont(new Font("SansSerif", Font.PLAIN, 18));
        playerTable.setRowHeight(30);
        playerTable.getTableHeader().setFont(customFont.deriveFont(Font.PLAIN, 24));
        playerTable.getTableHeader().setBackground(Color.BLACK);
        playerTable.getTableHeader().setForeground(Color.WHITE);

        // Set Background Color of Table to White
        playerTable.setBackground(Color.WHITE);
        playerTable.setForeground(Color.BLACK);
        playerTable.setSelectionBackground(new Color(230, 230, 230));  // Light gray for selected row
        playerTable.setSelectionForeground(Color.BLACK);

        // Scroll Pane for the table
        JScrollPane tableScrollPane = new JScrollPane(playerTable);
        tableScrollPane.setPreferredSize(new Dimension(700, 400));
        tableScrollPane.setBorder(BorderFactory.createEmptyBorder());
        tableScrollPane.getViewport().setBackground(Color.WHITE);

        //Invisible Scroll Bar
        tableScrollPane.getVerticalScrollBar().setPreferredSize(new Dimension(0, 0));
        tableScrollPane.getVerticalScrollBar().setOpaque(false);

        // Button Panel for Create and Cancel Buttons
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttonPanel.setBackground(Color.WHITE);

        JButton updatePlayerButton = new JButton("Update Player");
        JButton cancelButton = new JButton("Cancel");

        updatePlayerButton.setForeground(Color.WHITE);
        updatePlayerButton.setBorder(AdminCreatePlayerView.createButtonRoundedBorder(updatePlayerButton, 10, Color.BLACK));

        cancelButton.setForeground(Color.BLACK);
        cancelButton.setBorder(AdminCreatePlayerView.createButtonRoundedBorder(cancelButton, 10, Color.WHITE));

        // Add Buttons to Panel
        buttonPanel.add(cancelButton);
        buttonPanel.add(updatePlayerButton);

        // Button Functions
        cancelButton.addActionListener(e -> updatePlayerFrame.dispose()); // Close Update Player Frame

        updatePlayerButton.addActionListener(e -> {
            showUpdatePlayerDialog(updatePlayerFrame, playerTable);
        });

        // Add Panels to Main Panel
        mainPanel.add(topPanel, BorderLayout.NORTH);  // Title at the top
        mainPanel.add(tableScrollPane, BorderLayout.CENTER);  // Table in the center
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);  // Buttons at the bottom

        // Set Main Panel as Content Pane
        updatePlayerFrame.setContentPane(mainPanel);
        updatePlayerFrame.setVisible(true);
        
        return updatePlayerFrame;
    }

    public static JDialog showUpdatePlayerDialog(JFrame parentFrame, JTable playerTable) {
        int selectedRow = playerTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(parentFrame, "Please select a player to update.", "No Player Selected", JOptionPane.WARNING_MESSAGE);
            return null;
        }
    
        // Get the current player data
        DefaultTableModel model = (DefaultTableModel) playerTable.getModel();
        String username = model.getValueAt(selectedRow, 1).toString();
        String password = model.getValueAt(selectedRow, 2).toString();
    
        // Create the update dialog
        JDialog updateDialog = new JDialog(parentFrame, "Update Player - " + username, true);
        updateDialog.setSize(400, 400);
        updateDialog.setLocationRelativeTo(parentFrame);
        updateDialog.setLayout(new BorderLayout(10, 10));
        updateDialog.getContentPane().setBackground(Color.WHITE);
    
        // Create form panel
        JPanel formPanel = new JPanel(new GridLayout(2, 2, 10, 20));
        formPanel.setBackground(Color.WHITE);
        formPanel.setBorder(BorderFactory.createEmptyBorder(30, 20, 30, 20));
    
        // Username field
        JLabel usernameLabel = new JLabel("Username:");
        usernameLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        JTextField usernameField = new JTextField(username);
        usernameField.setFont(new Font("SansSerif", Font.PLAIN, 16));
    
        // Password field
        JLabel passwordLabel = new JLabel("Password:");
        passwordLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        JTextField passwordField = new JTextField(password);
        passwordField.setFont(new Font("SansSerif", Font.PLAIN, 16));
    
        // Add components to form panel
        formPanel.add(usernameLabel);
        formPanel.add(usernameField);
        formPanel.add(passwordLabel);
        formPanel.add(passwordField);
    
        // Button panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 10));
        buttonPanel.setBackground(Color.WHITE);
    
        // Cancel button
        JButton cancelButton = new JButton("Cancel");
        cancelButton.setForeground(Color.WHITE);
        cancelButton.setBorder(AdminCreatePlayerView.createButtonRoundedBorder(cancelButton, 10, Color.BLACK));
        cancelButton.addActionListener(e -> updateDialog.dispose());
    
        // Save Changes button
        JButton saveButton = new JButton("Save Changes");
        saveButton.setForeground(Color.WHITE);
        saveButton.setBorder(AdminCreatePlayerView.createButtonRoundedBorder(saveButton, 10, Color.BLACK));
    
        // Add action listener to Save Changes button
        saveButton.addActionListener(e -> {
            try {
                // Get the updated values
                String newUsername = usernameField.getText();
                String newPassword = passwordField.getText();
                
                // Validate input
                if (newUsername.isEmpty() || newPassword.isEmpty()) {
                    JOptionPane.showMessageDialog(updateDialog, 
                        "Username and password cannot be empty", 
                        "Validation Error", 
                        JOptionPane.ERROR_MESSAGE);
                    return;
                }
                
                // Update the table model
                model.setValueAt(newUsername, selectedRow, 1);
                model.setValueAt(newPassword, selectedRow, 2);

                //Updates the sql
                AdminUpdatePlayerController.updatePlayer(username, newUsername, newPassword);
                
                // Close the dialog
                updateDialog.dispose();
                
                // Show success message
                JOptionPane.showMessageDialog(parentFrame, 
                    "Player updated successfully", 
                    "Success", 
                    JOptionPane.INFORMATION_MESSAGE);
                    
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(updateDialog, 
                    "Error updating player: " + ex.getMessage(), 
                    "Update Error", 
                    JOptionPane.ERROR_MESSAGE);
            }
        });
        
        // Add buttons to button panel
        buttonPanel.add(cancelButton);
        buttonPanel.add(saveButton);
        
        // Add panels to dialog
        updateDialog.add(formPanel, BorderLayout.CENTER);
        updateDialog.add(buttonPanel, BorderLayout.SOUTH);
        
        // Make sure the dialog is visible and properly sized
        updateDialog.pack();
        updateDialog.setVisible(true);
        
        return updateDialog;
    }

    public static void goBackToMainView() {
        SwingUtilities.invokeLater(() -> {
            AdminMainView adminMainView = new AdminMainView();
            adminMainView.createAndShowGUI();
        });
    }
}