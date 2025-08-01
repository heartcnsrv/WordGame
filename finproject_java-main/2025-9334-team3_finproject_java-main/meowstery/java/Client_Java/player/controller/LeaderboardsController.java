package Client_Java.player.controller;

import Client_Java.player.model.LeaderboardModel;
import Client_Java.player.view.LeaderboardsView;
import service.PlayerAccount;
import Server_Java.CORBA.PlayerCORBA;
import service.LeaderboardService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class LeaderboardsController {
    private LeaderboardModel model;
    private LeaderboardsView view;
    private static final int TOP_PLAYERS_LIMIT = 5;

    public LeaderboardsController() {
        this.model = new LeaderboardModel();
        this.view = new LeaderboardsView();

        // Load leaderboard data
        loadLeaderboardData();
    }

    private void loadLeaderboardData() {
        try {
            // Get top players from model
            PlayerAccount[] topPlayers = model.getTopPlayers(TOP_PLAYERS_LIMIT);

            // Get table model from view
            DefaultTableModel tableModel = view.getTableModel();

            // Clear existing data
            tableModel.setRowCount(0);

            // Add top players to table
            for (PlayerAccount player : topPlayers) {
                tableModel.addRow(new Object[] {
                        player.username,
                        player.wins
                });
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(view.getFrame(),
                    "Error loading leaderboard data: " + e.getMessage(),
                    "Leaderboard Error",
                    JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    public void showLeaderboard() {
        // Refresh data before showing
        loadLeaderboardData();

        // Show the view
        SwingUtilities.invokeLater(() -> view.showLeaderboard());
    }

    public LeaderboardsView getView() {
        return view;
    }

    /**
     * Increment the win count for a player in the leaderboard DB
     */
    public void updatePlayerWins(String username) {
        try {
            LeaderboardService leaderboardService = PlayerCORBA.getInstance().getLeaderboardService();
            if (leaderboardService != null) {
                leaderboardService.incrementWins(username);
                System.out.println("[LeaderboardsController] Updated leaderboard wins for: " + username);
            } else {
                System.err.println("[LeaderboardsController] LeaderboardService is null, cannot update wins.");
            }
        } catch (Exception e) {
            System.err.println("[LeaderboardsController] Error updating leaderboard wins: " + e.getMessage());
        }
    }
}