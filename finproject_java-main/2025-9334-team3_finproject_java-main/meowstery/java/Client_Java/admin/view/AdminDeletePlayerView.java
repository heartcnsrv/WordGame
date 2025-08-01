package Client_Java.admin.view;

import Client_Java.admin.controller.DeletePlayerController;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.io.IOException;

public class AdminDeletePlayerView {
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

    public static void deletePlayer() {
        loadCustomFont();
        JFrame deletePlayerFrame = new JFrame("Meowstery Delete Player Panel");

        // Frame Customization
        deletePlayerFrame.setSize(800, 500);
        deletePlayerFrame.setLocationRelativeTo(null);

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

        // Delete Player Label
        JLabel deletePlayerLabel = new JLabel("Delete Player", SwingConstants.CENTER);
        deletePlayerLabel.setFont(customFont.deriveFont(Font.PLAIN, 40f));
        deletePlayerLabel.setForeground(Color.BLACK);
        deletePlayerLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        topPanel.add(deletePlayerLabel); // Add label to the top panel
        topPanel.add(Box.createVerticalStrut(30));

        // Create an empty table with column headers
        String[] columnNames = {"Player ID", "Username", "Password", "Wins", "Logged In"};
        DefaultTableModel tableModel = new DefaultTableModel(columnNames, 0);
        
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

        JButton deletePlayerButton = new JButton("Delete Player");
        JButton cancelButton = new JButton("Cancel");

        deletePlayerButton.setForeground(Color.WHITE);
        deletePlayerButton.setBorder(AdminCreatePlayerView.createButtonRoundedBorder(deletePlayerButton, 10, Color.BLACK));

        cancelButton.setForeground(Color.BLACK);
        cancelButton.setBorder(AdminCreatePlayerView.createButtonRoundedBorder(cancelButton, 10, Color.WHITE));

        // Add Buttons to Panel
        buttonPanel.add(cancelButton);
        buttonPanel.add(deletePlayerButton);

        // Add Panels to Main Panel
        mainPanel.add(topPanel, BorderLayout.NORTH);  // Title at the top
        mainPanel.add(tableScrollPane, BorderLayout.CENTER);  // Table in the center
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);  // Buttons at the bottom

        // Set Main Panel as Content Pane
        deletePlayerFrame.setContentPane(mainPanel);
        deletePlayerFrame.setVisible(true);
        
        // Initialize the controller after the UI is set up
        try {
            new DeletePlayerController(deletePlayerFrame);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(deletePlayerFrame,
                "Error initializing Delete Player Controller: " + e.getMessage(),
                "Error",
                JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }
}

