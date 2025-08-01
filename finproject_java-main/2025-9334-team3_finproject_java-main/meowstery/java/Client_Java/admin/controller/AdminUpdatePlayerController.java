package Client_Java.admin.controller;

import Server_Java.CORBA.AdminCORBA;
import Client_Java.admin.view.AdminUpdatePlayerView;
import service.PlayerAccount;
import service.AlreadyExists;
import service.NotFound;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class AdminUpdatePlayerController {
    private JFrame updatePlayerFrame;
    private JTable playerTable;
    private DefaultTableModel tableModel;

    public AdminUpdatePlayerController() {
        try {
            // Initialize the view
            updatePlayerFrame = AdminUpdatePlayerView.updatePlayer();
            
            // Find the JTable component from the frame
            findTableComponent();
            
            // Load player data from CORBA
            loadPlayerData();
            
            // Set up button listeners to handle actions
            setupButtonListeners();
            
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, 
                "Error initializing Admin Update Player Controller: " + e.getMessage(),
                "Error", 
                JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    public static boolean updatePlayer(String username, String newUsername, String newPassword) throws AlreadyExists, NotFound {
        AdminCORBA corba = AdminCORBA.getInstance();
        corba.getAdminService().updatePlayer(username, newUsername, newPassword);
        return true;
    }

    private void findTableComponent() {
        // Find the JTable component in the frame (it's inside a JScrollPane)
        JScrollPane scrollPane = null;
        for (Component comp : updatePlayerFrame.getContentPane().getComponents()) {
            if (comp instanceof JScrollPane) {
                scrollPane = (JScrollPane) comp;
                break;
            }
        }
        
        if (scrollPane == null) {
            // Try to find it in the center of a BorderLayout
            if (updatePlayerFrame.getContentPane().getLayout() instanceof BorderLayout) {
                Component centerComp = ((BorderLayout) updatePlayerFrame.getContentPane().getLayout())
                        .getLayoutComponent(updatePlayerFrame.getContentPane(), BorderLayout.CENTER);
                if (centerComp instanceof JScrollPane) {
                    scrollPane = (JScrollPane) centerComp;
                }
            }
        }
        
        if (scrollPane != null) {
            Component viewComp = scrollPane.getViewport().getView();
            if (viewComp instanceof JTable) {
                playerTable = (JTable) viewComp;
                tableModel = (DefaultTableModel) playerTable.getModel();
            }
        }
        
        if (playerTable == null) {
            throw new RuntimeException("Could not find player table in the view");
        }
    }
    
    private void loadPlayerData() {
        try {
            // Get the AdminService from CORBA
            AdminCORBA corba = AdminCORBA.getInstance();
            
            // Clear existing table data
            tableModel.setRowCount(0);
            
            // Search for all players (empty keyword searches for all)
            PlayerAccount[] players = corba.getAdminService().searchPlayer("");
            
            if (players != null) {
                for (PlayerAccount player : players) {
                    // Add data to table model
                    tableModel.addRow(new Object[] {
                        player.playerId,
                        player.username,
                        player.password
                    });
                }
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(updatePlayerFrame, 
                "Error loading player data: " + e.getMessage(),
                "Database Error", 
                JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }
    
    private void setupButtonListeners() {
        // Find Update and Cancel buttons
        JButton updateButton = null;
        JButton cancelButton = null;
        
        // Look for buttons in the south panel (using BorderLayout)
        if (updatePlayerFrame.getContentPane().getLayout() instanceof BorderLayout) {
            Component southComp = ((BorderLayout) updatePlayerFrame.getContentPane().getLayout())
                    .getLayoutComponent(updatePlayerFrame.getContentPane(), BorderLayout.SOUTH);
            
            if (southComp instanceof JPanel) {
                JPanel buttonPanel = (JPanel) southComp;
                for (Component comp : buttonPanel.getComponents()) {
                    if (comp instanceof JButton) {
                        if (((JButton) comp).getText().equals("Update Player")) {
                            updateButton = (JButton) comp;
                        } else if (((JButton) comp).getText().equals("Cancel")) {
                            cancelButton = (JButton) comp;
                        }
                    }
                }
            }
        }
        
        // Set up the Update Player button
        if (updateButton != null) {
            // Remove existing listeners to avoid duplicates
            for (ActionListener listener : updateButton.getActionListeners()) {
                updateButton.removeActionListener(listener);
            }
            
            // Add our own listener
            updateButton.addActionListener(e -> showUpdateDialog());
        }
        
        // Set up the Cancel button
        if (cancelButton != null) {
            // Remove existing listeners to avoid duplicates
            for (ActionListener listener : cancelButton.getActionListeners()) {
                cancelButton.removeActionListener(listener);
            }
            
            // Add our own listener
            cancelButton.addActionListener(e -> updatePlayerFrame.dispose());
        }
    }
    
    private void showUpdateDialog() {
        int selectedRow = playerTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(updatePlayerFrame, 
                "Please select a player to update.", 
                "No Player Selected", 
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        // Get the current player data
        String playerId = tableModel.getValueAt(selectedRow, 0).toString();
        String username = tableModel.getValueAt(selectedRow, 1).toString();
        String password = tableModel.getValueAt(selectedRow, 2).toString();
        
        // Create a dialog for updating the player
        JDialog updateDialog = new JDialog(updatePlayerFrame, "Update Player - " + username, true);
        updateDialog.setSize(400, 250);
        updateDialog.setLocationRelativeTo(updatePlayerFrame);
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
        
        // Create buttons with proper styling
        JButton cancelButton = new JButton("Cancel");
        cancelButton.setForeground(Color.WHITE);
        cancelButton.setBackground(Color.BLACK);
        
        JButton saveButton = new JButton("Save Changes");
        saveButton.setForeground(Color.WHITE);
        saveButton.setBackground(Color.BLACK);
        
        // Add action listener to Cancel button
        cancelButton.addActionListener(e -> updateDialog.dispose());
        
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
                
                // Update the player in the database
                AdminCORBA corba = AdminCORBA.getInstance();
                try {
                    corba.getAdminService().updatePlayer(username, newUsername, newPassword);
                    
                    // Update the table model
                    tableModel.setValueAt(newUsername, selectedRow, 1);
                    tableModel.setValueAt(newPassword, selectedRow, 2);
                    
                    // Close the dialog
                    updateDialog.dispose();
                    
                    // Show success message
                    JOptionPane.showMessageDialog(updatePlayerFrame, 
                        "Player updated successfully", 
                        "Success", 
                        JOptionPane.INFORMATION_MESSAGE);
                } catch (AlreadyExists ex) {
                    JOptionPane.showMessageDialog(updateDialog, 
                        "Username already exists: " + ex.getMessage(), 
                        "Update Error", 
                        JOptionPane.ERROR_MESSAGE);
                } catch (NotFound ex) {
                    JOptionPane.showMessageDialog(updateDialog, 
                        "Player not found: " + ex.getMessage(), 
                        "Update Error", 
                        JOptionPane.ERROR_MESSAGE);
                }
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
    }
    
    private void setupDialogSaveButton(JDialog dialog) {
        // Try to get the save button directly from the client properties
        JButton saveButton = (JButton) dialog.getRootPane().getClientProperty("updateButton");
        
        // If not found through client properties, search through components
        if (saveButton == null) {
            // Look through all container components to find the save button
            Component[] components = dialog.getContentPane().getComponents();
            for (Component comp : components) {
                if (comp instanceof JPanel) {
                    JPanel panel = (JPanel) comp;
                    for (Component panelComp : panel.getComponents()) {
                        if (panelComp instanceof JButton && 
                            ((JButton) panelComp).getText().equals("Save Changes")) {
                            saveButton = (JButton) panelComp;
                            break;
                        } else if (panelComp instanceof JPanel) {
                            // Check deeper for button panel
                            for (Component deepComp : ((JPanel) panelComp).getComponents()) {
                                if (deepComp instanceof JButton && 
                                    ((JButton) deepComp).getText().equals("Save Changes")) {
                                    saveButton = (JButton) deepComp;
                                    break;
                                }
                            }
                        }
                    }
                }
            }
        }
        
        if (saveButton != null) {
            // Remove existing listeners
            for (ActionListener listener : saveButton.getActionListeners()) {
                saveButton.removeActionListener(listener);
            }
            
            // Add our handler
            saveButton.addActionListener(e -> handlePlayerUpdate(dialog));
            
            // Make sure the button is enabled
            saveButton.setEnabled(true);
            
            // Debug statement
            System.out.println("Save button found and action listener attached");
        } else {
            System.out.println("Save button not found in the dialog");
        }
    }
    
    private void handlePlayerUpdate(JDialog dialog) {
        try {
            // Get the selected row from the table
            int selectedRow = playerTable.getSelectedRow();
            if (selectedRow == -1) {
                JOptionPane.showMessageDialog(dialog, 
                    "No player selected", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            // Find the text fields in the dialog
            JTextField usernameField = null;
            JTextField passwordField = null;
            
            // Better approach to find form fields by finding the form panel directly
            Component[] components = dialog.getContentPane().getComponents();
            for (Component comp : components) {
                if (comp instanceof JPanel) {
                    // This should be the form panel with GridBagLayout
                    if (((JPanel) comp).getLayout() instanceof GridBagLayout) {
                        JPanel formPanel = (JPanel) comp;
                        Component[] formComponents = formPanel.getComponents();
                        
                        // Iterate through all components in the form panel
                        for (int i = 0; i < formComponents.length; i++) {
                            if (formComponents[i] instanceof JTextField) {
                                // First text field should be username
                                if (usernameField == null) {
                                    usernameField = (JTextField) formComponents[i];
                                } 
                                // Second text field should be password
                                else if (passwordField == null) {
                                    passwordField = (JTextField) formComponents[i];
                                    break;
                                }
                            }
                        }
                        break; // We found the form panel, no need to continue
                    }
                }
            }
            
            // If we couldn't find the fields using the simpler approach, fall back to the detailed search
            if (usernameField == null || passwordField == null) {
                // Search through the dialog's components using the original approach
                for (Component comp : components) {
                    if (comp instanceof JPanel) {
                        Component[] panelComps = ((JPanel) comp).getComponents();
                        for (Component panelComp : panelComps) {
                            if (panelComp instanceof JTextField) {
                                if (usernameField == null) {
                                    usernameField = (JTextField) panelComp;
                                } else if (passwordField == null) {
                                    passwordField = (JTextField) panelComp;
                                    break;
                                }
                            } else if (panelComp instanceof JPanel) {
                                // Look deeper for GridBagLayout panel with text fields
                                JPanel deepPanel = (JPanel) panelComp;
                                Component[] formComps = deepPanel.getComponents();
                                for (Component formComp : formComps) {
                                    if (formComp instanceof JTextField) {
                                        // Skip player ID field if it's read-only
                                        if (!((JTextField) formComp).isEditable()) {
                                            continue;
                                        }
                                        
                                        if (usernameField == null) {
                                            usernameField = (JTextField) formComp;
                                        } else if (passwordField == null) {
                                            passwordField = (JTextField) formComp;
                                            break;
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            
            if (usernameField == null || passwordField == null) {
                JOptionPane.showMessageDialog(dialog, 
                    "Could not find username or password fields",
                    "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            // Get the values for update
            String oldUsername = tableModel.getValueAt(selectedRow, 1).toString();
            String newUsername = usernameField.getText().trim();
            String newPassword = passwordField.getText().trim();
            
            // Validate input
            if (newUsername.isEmpty() || newPassword.isEmpty()) {
                JOptionPane.showMessageDialog(dialog,
                    "Username and password cannot be empty",
                    "Validation Error",
                    JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            System.out.println("Updating player: " + oldUsername + " to " + newUsername + " with password: " + newPassword);
            
            // Update the player through CORBA
            AdminCORBA corba = AdminCORBA.getInstance();
            corba.getAdminService().updatePlayer(oldUsername, newUsername, newPassword);
            
            // Close the dialog
            dialog.dispose();
            
            // Refresh the table data
            loadPlayerData();
            
            // Show success message
            JOptionPane.showMessageDialog(updatePlayerFrame, 
                "Player updated successfully",
                "Success", 
                JOptionPane.INFORMATION_MESSAGE);
            
            // Close the update player frame and go back to admin main view
            updatePlayerFrame.dispose();
            
            // Create a new instance of AdminMainView (optional)
            // If AdminMainView is already open, you may not need this
            SwingUtilities.invokeLater(() -> {
                AdminUpdatePlayerView.goBackToMainView();
            });
            
        } catch (AlreadyExists e) {
            JOptionPane.showMessageDialog(dialog, 
                "Username already exists: " + e.getMessage(),
                "Update Error", 
                JOptionPane.ERROR_MESSAGE);
        } catch (NotFound e) {
            JOptionPane.showMessageDialog(dialog, 
                "Player not found: " + e.getMessage(),
                "Update Error", 
                JOptionPane.ERROR_MESSAGE);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(dialog, 
                "Error updating player: " + e.getMessage(),
                "Update Error", 
                JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }
}
