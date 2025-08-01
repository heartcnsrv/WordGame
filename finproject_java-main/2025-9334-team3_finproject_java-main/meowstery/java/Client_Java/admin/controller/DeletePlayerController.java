package Client_Java.admin.controller;

import Server_Java.CORBA.AdminCORBA;
import service.NotFound;
import service.PlayerAccount;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionListener;

public class DeletePlayerController {
    private JFrame deletePlayerFrame;
    private JTable playerTable;
    private DefaultTableModel tableModel;

    public DeletePlayerController(JFrame frame) {
        this.deletePlayerFrame = frame;
        
        // Find the JTable component from the frame
        findTableComponent();
        
        // Load player data from CORBA
        loadPlayerData();
        
        // Set up button listeners to handle actions
        setupButtonListeners();
    }
    
    private void findTableComponent() {
        // Find the JTable component in the frame (it's inside a JScrollPane)
        JScrollPane scrollPane = null;
        for (Component comp : deletePlayerFrame.getContentPane().getComponents()) {
            if (comp instanceof JScrollPane) {
                scrollPane = (JScrollPane) comp;
                break;
            }
        }
        
        if (scrollPane == null) {
            // Try to find it in the center of a BorderLayout
            if (deletePlayerFrame.getContentPane().getLayout() instanceof BorderLayout) {
                Component centerComp = ((BorderLayout) deletePlayerFrame.getContentPane().getLayout())
                        .getLayoutComponent(deletePlayerFrame.getContentPane(), BorderLayout.CENTER);
                if (centerComp instanceof JScrollPane) {
                    scrollPane = (JScrollPane) centerComp;
                }
            }
        }
        
        if (scrollPane != null) {
            Component viewComp = scrollPane.getViewport().getView();
            if (viewComp instanceof JTable) {
                playerTable = (JTable) viewComp;
                
                // Update the table model with the correct columns
                String[] columnNames = {"Player ID", "Username", "Password", "Wins", "Logged In"};
                tableModel = new DefaultTableModel(columnNames, 0);
                playerTable.setModel(tableModel);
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
                        player.password,
                        player.wins,
                        player.isLoggedIn
                    });
                }
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(deletePlayerFrame, 
                "Error loading player data: " + e.getMessage(),
                "Database Error", 
                JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }
    
    private void setupButtonListeners() {
        // Find Delete and Cancel buttons
        JButton deleteButton = null;
        JButton cancelButton = null;
        
        // Look for buttons in the south panel (using BorderLayout)
        if (deletePlayerFrame.getContentPane().getLayout() instanceof BorderLayout) {
            Component southComp = ((BorderLayout) deletePlayerFrame.getContentPane().getLayout())
                    .getLayoutComponent(deletePlayerFrame.getContentPane(), BorderLayout.SOUTH);
            
            if (southComp instanceof JPanel) {
                JPanel buttonPanel = (JPanel) southComp;
                for (Component comp : buttonPanel.getComponents()) {
                    if (comp instanceof JButton) {
                        if (((JButton) comp).getText().equals("Delete Player")) {
                            deleteButton = (JButton) comp;
                        } else if (((JButton) comp).getText().equals("Cancel")) {
                            cancelButton = (JButton) comp;
                        }
                    }
                }
            }
        }
        
        // Set up the Delete Player button
        if (deleteButton != null) {
            // Remove existing listeners to avoid duplicates
            for (ActionListener listener : deleteButton.getActionListeners()) {
                deleteButton.removeActionListener(listener);
            }
            
            // Add our own listener
            deleteButton.addActionListener(e -> deleteSelectedPlayer());
        }
        
        // Set up the Cancel button
        if (cancelButton != null) {
            // Remove existing listeners to avoid duplicates
            for (ActionListener listener : cancelButton.getActionListeners()) {
                cancelButton.removeActionListener(listener);
            }
            
            // Add our own listener
            cancelButton.addActionListener(e -> deletePlayerFrame.dispose());
        }
    }
    
    private void deleteSelectedPlayer() {
        int selectedRow = playerTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(deletePlayerFrame, 
                "Please select a player to delete.", 
                "No Player Selected", 
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        // Get the username of the selected player
        String username = tableModel.getValueAt(selectedRow, 1).toString();
        
        // Confirm deletion
        int confirm = JOptionPane.showConfirmDialog(deletePlayerFrame,
            "Are you sure you want to delete player '" + username + "'?",
            "Confirm Deletion",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE);
            
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        
        try {
            // Delete the player through CORBA
            AdminCORBA corba = AdminCORBA.getInstance();
            corba.getAdminService().removePlayer(username);
            
            // Remove the player from the table
            tableModel.removeRow(selectedRow);
            
            // Show success message
            JOptionPane.showMessageDialog(deletePlayerFrame,
                "Player '" + username + "' has been deleted successfully.",
                "Success",
                JOptionPane.INFORMATION_MESSAGE);
                
        } catch (NotFound e) {
            JOptionPane.showMessageDialog(deletePlayerFrame,
                "Player not found: " + e.getMessage(),
                "Delete Error",
                JOptionPane.ERROR_MESSAGE);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(deletePlayerFrame,
                "Error deleting player: " + e.getMessage(),
                "Delete Error",
                JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }
}