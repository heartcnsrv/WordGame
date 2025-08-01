package Client_Java.player.view;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.io.IOException;

import Client_Java.admin.view.AdminCreatePlayerView;
import Client_Java.admin.view.AdminMainView;

public class LeaderboardsView {
    private static Font customFont;
    private JFrame leaderboardFrame;
    private JTable leaderboardTable;
    private DefaultTableModel tableModel;

    public LeaderboardsView() {
        loadCustomFont();
        initializeUI();
    }

    private static void loadCustomFont() {
        try {
            customFont = Font.createFont(Font.TRUETYPE_FONT, new File("2025-9334-team3_finproject_java-main/meowstery/res/Barriecito-Regular.ttf")).deriveFont(36f);
            GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
            ge.registerFont(customFont);
        } catch (FontFormatException | IOException e) {
            customFont = new Font("SansSerif", Font.BOLD, 36);
        }
    }

    private void initializeUI() {
        leaderboardFrame = new JFrame("Meowstery Leaderboard");

        // Frame Customization
        leaderboardFrame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        leaderboardFrame.setSize(700, 500);
        leaderboardFrame.setLocationRelativeTo(null);

        // Main Panel with BorderLayout
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(Color.WHITE);
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 40, 20, 40));

        // Top Panel for Title
        JPanel topPanel = new JPanel();
        topPanel.setLayout(new BoxLayout(topPanel, BoxLayout.Y_AXIS));
        topPanel.setBackground(Color.WHITE);
        topPanel.add(Box.createVerticalStrut(15));

        // Removed the WavyTitlePanel

        // Leaderboard Label
        JLabel leaderboardLabel = new JLabel("MEOWBOARD", SwingConstants.CENTER);
        leaderboardLabel.setFont(customFont.deriveFont(Font.PLAIN, 40f));
        leaderboardLabel.setForeground(Color.BLACK);
        leaderboardLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        topPanel.add(leaderboardLabel); // Add label to the top panel
        topPanel.add(Box.createVerticalStrut(30));

        // Set up table with column headers but no data
        String[] columnNames = {"Username", "Meows"};
        tableModel = new DefaultTableModel(columnNames, 0);

        // Leaderboard Table Customization
        leaderboardTable = new JTable(tableModel);
        leaderboardTable.setFont(new Font("SansSerif", Font.PLAIN, 18));
        leaderboardTable.setRowHeight(30);
        leaderboardTable.getTableHeader().setFont(customFont.deriveFont(Font.PLAIN, 24));
        leaderboardTable.getTableHeader().setBackground(Color.BLACK);
        leaderboardTable.getTableHeader().setForeground(Color.WHITE);

        // Set Background Color of Table to White
        leaderboardTable.setBackground(Color.WHITE);
        leaderboardTable.setForeground(Color.BLACK);
        leaderboardTable.setSelectionBackground(new Color(230, 230, 230));  // Light gray for selected row
        leaderboardTable.setSelectionForeground(Color.BLACK);

        // Center the text in all columns
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(JLabel.CENTER);
        leaderboardTable.getColumnModel().getColumn(0).setCellRenderer(centerRenderer);
        leaderboardTable.getColumnModel().getColumn(1).setCellRenderer(centerRenderer);

        // Center the column headers
        ((DefaultTableCellRenderer)leaderboardTable.getTableHeader().getDefaultRenderer())
                .setHorizontalAlignment(JLabel.CENTER);

        // Scroll Pane for the table
        JScrollPane tableScrollPane = new JScrollPane(leaderboardTable);
        tableScrollPane.setPreferredSize(new Dimension(600, 400));
        tableScrollPane.setBorder(BorderFactory.createEmptyBorder());
        tableScrollPane.getViewport().setBackground(Color.WHITE);

        // Invisible Scroll Bar
        tableScrollPane.getVerticalScrollBar().setPreferredSize(new Dimension(0, 0));
        tableScrollPane.getVerticalScrollBar().setOpaque(false);

        // Button Panel for Back Button
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttonPanel.setBackground(Color.WHITE);

        JButton backButton = new JButton("Back");
        backButton.setForeground(Color.BLACK);
        backButton.setBorder(AdminCreatePlayerView.createButtonRoundedBorder(backButton, 10, Color.WHITE));

        // Add Button to Panel
        buttonPanel.add(backButton);

        // Button Functions
        backButton.addActionListener(e -> leaderboardFrame.dispose()); // Close Leaderboard Frame

        // Add Panels to Main Panel
        mainPanel.add(topPanel, BorderLayout.NORTH);  // Title at the top
        mainPanel.add(tableScrollPane, BorderLayout.CENTER);  // Table in the center
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);  // Button at the bottom

        // Set Main Panel as Content Pane
        leaderboardFrame.setContentPane(mainPanel);
    }

    public JFrame getFrame() {
        return leaderboardFrame;
    }

    public JTable getTable() {
        return leaderboardTable;
    }

    public DefaultTableModel getTableModel() {
        return tableModel;
    }

    public void showLeaderboard() {
        leaderboardFrame.setVisible(true);
    }
}