package Client_Java.admin.controller;

import Client_Java.admin.model.*;
import Client_Java.admin.view.*;
import Server_Java.implementations.GameManagerServiceImpl;

import javax.swing.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

public class AdminMainController {
    private AdminMainModel model;
    private AdminMainView view;

    public AdminMainController(AdminMainModel model, AdminMainView view) {
        this.model = model;
        this.view = view;
        setupListeners();
    }

    // for committing
    private void setupListeners() {
        // Attach listeners to each button
        view.getCreatePlayerButton()
                .addActionListener(e -> Client_Java.admin.view.AdminCreatePlayerView.createPlayer());
        view.getDeletePlayerButton()
                .addActionListener(e -> Client_Java.admin.view.AdminDeletePlayerView.deletePlayer());
        view.getUpdatePlayerButton()
                .addActionListener(e -> new Client_Java.admin.controller.AdminUpdatePlayerController());
        view.getChangeMatchmakingTimeButton()
                .addActionListener(e -> Client_Java.admin.view.AdminChangeMatchmakingTimeView.changeMatchmakingTime());
        view.getChangeRoundTimeButton()
                .addActionListener(e -> Client_Java.admin.view.AdminChangeRoundTimeView.changeRoundTime());
        view.getLogoutButton().addActionListener(e -> handleLogout());
    }

    private void handleLogout() {
        JFrame frame = view.getFrame();
        int response = javax.swing.JOptionPane.showConfirmDialog(
                frame,
                "Are you sure you want to log out?",
                "Confirm Logout",
                javax.swing.JOptionPane.YES_NO_OPTION,
                javax.swing.JOptionPane.QUESTION_MESSAGE);

        if (response == javax.swing.JOptionPane.YES_OPTION) {
            try {
                String sessionId = Client_Java.admin.controller.AdminLoginController.lastSessionId;
                if (sessionId != null) {
                    // Call the logout service without expecting a return value
                    Server_Java.CORBA.AdminCORBA.getInstance().getLoginService().logoutPlayer(sessionId);
                    System.out.println("Logout request sent");
                }
            } catch (Exception ex) {
                System.err.println("Logout failed: " + ex.getMessage());
                javax.swing.JOptionPane.showMessageDialog(frame,
                        "Error during logout: " + ex.getMessage(),
                        "Logout Error",
                        javax.swing.JOptionPane.ERROR_MESSAGE);
            }

            frame.dispose();
            javax.swing.SwingUtilities.invokeLater(() -> {
                Client_Java.MeowsteryClient client = new Client_Java.MeowsteryClient();
                client.setVisible(true);
                client.showLoginButtons();

                // Reinitialize CORBA connections
                String ip = client.getServerIp();
                String[] newOrbArgs = {
                        "-ORBInitialHost", ip,
                        "-ORBInitialPort", "1050"
                };

                Server_Java.CORBA.AdminCORBA.getInstance(newOrbArgs);
                Server_Java.CORBA.PlayerCORBA.getInstance(newOrbArgs);

                // Add action listeners for login buttons
                client.adminLoginButton.addActionListener(ae -> {
                    Client_Java.admin.controller.AdminLoginController adminLogin = new Client_Java.admin.controller.AdminLoginController(
                            newOrbArgs);
                    client.dispose();
                    adminLogin.showLogin();
                });

                client.playerLoginButton.addActionListener(ae -> {
                    Client_Java.player.controller.UserLoginController playerLogin = new Client_Java.player.controller.UserLoginController(
                            newOrbArgs);
                    client.dispose();
                    playerLogin.showLogin();
                });
            });
        }
    }
}