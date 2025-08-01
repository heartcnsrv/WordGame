package Client_Java.player.controller;

import Client_Java.MeowsteryClient;
import Client_Java.player.view.UserMainView;
import Client_Java.player.view.HowToPlayView;

import javax.swing.SwingUtilities;
import javax.swing.JOptionPane;

import Client_Java.player.controller.LeaderboardsController;
import Server_Java.CORBA.PlayerCORBA;
import Server_Java.CORBA.AdminCORBA;
import Client_Java.admin.controller.AdminLoginController;

public class UserMainController {
    private UserMainView view;
    private String username;

    public UserMainController(String username) {
        this.username = username;
        this.view = new UserMainView(username);
        attachHandlers();
    }

    public void showMainView() {
        // First ensure CORBA connections are working
        try {
            // Check if we need to reinitialize CORBA when returning from other screens
            try {
                System.out.println("[UserMainController] Checking CORBA connection before showing main view");
                PlayerCORBA.getInstance().getLoginService();
            } catch (Exception e) {
                System.err.println(
                        "[UserMainController] CORBA connection issue detected, reinitializing: " + e.getMessage());
                // Try to reinitialize if there's a connection issue
                try {
                    PlayerCORBA.getInstance().reinitialize();
                    Thread.sleep(500); // Small pause to let reinit complete
                } catch (Exception ex) {
                    System.err.println("[UserMainController] CORBA reinitialization failed: " + ex.getMessage());
                    // Continue anyway, as we'll show the view regardless
                }
            }
        } catch (Exception e) {
            System.err.println("[UserMainController] Error checking CORBA connection: " + e.getMessage());
        }

        // Now show the view
        SwingUtilities.invokeLater(() -> {
            // Make view visible
            view.setVisible(true);

            // Show welcome message with username
            view.updateWelcomeLabel("Welcome, " + username + "!");
        });
    }

    private void attachHandlers() {
        view.getPlayButton().addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                handlePlay();
            }
        });

        view.getLeaderboardsButton().addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                handleLeaderboards();
            }
        });

        view.getHowToPlayButton().addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                handleHowToPlay();
            }
        });

        view.getLeaveButton().addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                handleLeave();
            }
        });
    }

    private void handlePlay() {
        // Clear any existing timers
        clearMainMenuTimers();

        // First ensure CORBA connection is fresh before starting game
        try {
            System.out.println("[UserMainController] Refreshing CORBA connection before starting game");
            PlayerCORBA.getInstance().reinitialize();
            Thread.sleep(500); // Small pause to ensure reinitialization completes
        } catch (Exception e) {
            System.err.println("[UserMainController] Error refreshing CORBA connection: " + e.getMessage());
            // Continue anyway as we'll attempt to create the lobby
        }

        // Create a new lobby controller and show the lobby view
        view.dispose();
        SwingUtilities.invokeLater(() -> {
            LobbyController lobbyController = new LobbyController(username);
            lobbyController.showLobbyView();
        });
    }

    private void handleLeaderboards() {
        // Create and show leaderboards
        LeaderboardsController leaderboardsController = new LeaderboardsController();
        leaderboardsController.showLeaderboard();
    }

    private void handleHowToPlay() {
        view.dispose();
        HowToPlayView howToPlayView = new HowToPlayView(username);
        howToPlayView.setVisible(true);
    }

    private void handleLeave() {
        int response = JOptionPane.showConfirmDialog(
                view,
                "Are you sure you want to log out?",
                "Confirm Logout",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);

        if (response == JOptionPane.YES_OPTION) {
            try {
                // Get the last session ID in a safer way
                String sessionId = UserLoginController.lastSessionId;
                if (sessionId != null) {
                    PlayerCORBA.getInstance().getLoginService().logoutPlayer(sessionId);
                }
            } catch (Exception ex) {
                System.err.println("Logout failed: " + ex.getMessage());
            }

            view.dispose();
            SwingUtilities.invokeLater(() -> {
                MeowsteryClient client = new MeowsteryClient();
                client.setVisible(true);
                client.showLoginButtons();

                // Reinitialize CORBA connections
                String ip = client.getServerIp();
                String[] newOrbArgs = {
                        "-ORBInitialHost", ip,
                        "-ORBInitialPort", "1050"
                };

                AdminCORBA.getInstance(newOrbArgs);
                PlayerCORBA.getInstance(newOrbArgs);

                // Add action listeners for login buttons
                client.adminLoginButton.addActionListener(ae -> {
                    AdminLoginController adminLogin = new AdminLoginController(newOrbArgs);
                    client.dispose();
                    adminLogin.showLogin();
                });

                client.playerLoginButton.addActionListener(ae -> {
                    UserLoginController playerLogin = new UserLoginController(newOrbArgs);
                    client.dispose();
                    playerLogin.showLogin();
                });
            });
        }
    }

    /**
     * Clear any timers that might be running in the main menu
     */
    private void clearMainMenuTimers() {
        // Currently we don't have any timers in the main menu,
        // but this method is a placeholder for future needs
    }
}
