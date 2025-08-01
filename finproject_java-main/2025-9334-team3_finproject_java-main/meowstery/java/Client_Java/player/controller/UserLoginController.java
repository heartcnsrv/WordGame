package Client_Java.player.controller;

import Client_Java.MeowsteryClient;
import Client_Java.admin.controller.AdminLoginController;
import Client_Java.player.model.UserLoginModel;
import Client_Java.player.view.UserLoginView;
import Client_Java.player.view.UserMainView;
import Server_Java.CORBA.AdminCORBA;
import Server_Java.CORBA.PlayerCORBA;
import javax.swing.*;

/**
 * UserLoginController - handles login events from UserLoginView via
 * UserLoginModel.
 */
public class UserLoginController {
    private final UserLoginView view;
    private final UserLoginModel model;
    private final String[] orbArgs;
    public static String lastSessionId = null;

    public UserLoginController(String[] orbArgs) {
        // Initialize CORBA client and get stub
        PlayerCORBA.getInstance(orbArgs);
        this.orbArgs = orbArgs;

        // Initialize model and view
        this.model = new UserLoginModel();
        this.view = new UserLoginView();

        // Attach handlers
        attachHandlers();
    }

    public void showLogin() {
        SwingUtilities.invokeLater(() -> view.setVisible(true));
    }

    /**
     * Connect all buttons to their respective handlers
     */
    private void attachHandlers() {
        view.getLoginButton().addActionListener(e -> performLogin());
        view.getBackButton().addActionListener(e -> handleBack());
        view.getSignUpButton().addActionListener(e -> handleSignUp());
    }

    private void handleBack() {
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

            // Reinitialize CORBA connections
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

    private void handleSignUp() {
        view.dispose();
        SwingUtilities.invokeLater(() -> {
            UserRegisterController registerController = new UserRegisterController(orbArgs);
            registerController.showRegister();
        });
    }

    /**
     * Collect credentials, call model to verify, and handle the result.
     */
    private void performLogin() {
        String username = view.getUsername().trim();
        String password = view.getPassword().trim();

        if (username.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(view,
                    "Please enter both username and password",
                    "Login Error",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        try {
            if (model.verifyPlayerCredentials(username, password)) {
                lastSessionId = model.getSessionId(); // Store for later logout
                view.dispose();
                SwingUtilities.invokeLater(() -> {
                    UserMainController mainController = new UserMainController(username);
                    mainController.showMainView();
                });
            } else {
                JOptionPane.showMessageDialog(view,
                        "Invalid username or password",
                        "Login Failed",
                        JOptionPane.ERROR_MESSAGE);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(view,
                    "Login failed: " + ex.getMessage(),
                    "Login Error",
                    JOptionPane.ERROR_MESSAGE);
            ex.printStackTrace();
        }
    }
}