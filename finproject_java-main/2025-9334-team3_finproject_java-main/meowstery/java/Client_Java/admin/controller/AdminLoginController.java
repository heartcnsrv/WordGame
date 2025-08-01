package Client_Java.admin.controller;

import Client_Java.admin.model.AdminLoginModel;
import Client_Java.admin.model.AdminMainModel;
import Client_Java.admin.view.AdminLoginView;
import Client_Java.admin.view.AdminMainView;
import Server_Java.CORBA.AdminCORBA;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class AdminLoginController {
    private AdminLoginModel model;
    private AdminLoginView view;
    private boolean isMaximized = false;
    private Point initialClick;
    public static String lastSessionId = null;

    public AdminLoginController(String[] orbArgs) {
        // Initialize CORBA client and get stub
        AdminCORBA.getInstance(orbArgs);

        // Initialize model and view
        this.model = new AdminLoginModel();
        this.view = new AdminLoginView();

        // Set up listeners
        this.view.addLoginButtonListener(new LoginButtonListener());
        this.view.addBackButtonListener(e -> {
            view.dispose();
            SwingUtilities.invokeLater(() -> {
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
        });

        // Set up hover effects
        setupHoverEffects();

        // Add window drag functionality
        addWindowDragListener();
    }

    public void showLogin() {
        SwingUtilities.invokeLater(() -> view.setVisible(true));
    }

    private void setupHoverEffects() {
        // This method is now empty as the hover effects are no longer needed
    }

    private void addWindowDragListener() {
        view.addMouseListener(new MouseAdapter() {
            public void mousePressed(MouseEvent e) {
                initialClick = e.getPoint();
            }
        });

        view.addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                int thisX = view.getLocation().x;
                int thisY = view.getLocation().y;

                int xMoved = e.getX() - initialClick.x;
                int yMoved = e.getY() - initialClick.y;

                view.setLocation(thisX + xMoved, thisY + yMoved);
            }
        });
    }

    class LoginButtonListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            String username = view.getUsername().trim();
            String password = new String(view.getPassword()).trim();

            if (username.isEmpty() || password.isEmpty()) {
                JOptionPane.showMessageDialog(view,
                        "Please enter both username and password",
                        "Login Error",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }

            try {
                if (model.verifyAdminCredentials(username, password)) {
                    lastSessionId = model.getSessionId(); // Store for later logout
                    view.dispose(); // Close login frame
                    SwingUtilities.invokeLater(() -> {
                        AdminMainModel adminMainModel = new AdminMainModel();
                        adminMainModel.setAdminUsername(username);
                        adminMainModel.refreshDashboardStats();
                        AdminMainView mainView = new AdminMainView();
                        mainView.createAndShowGUI();
                        new AdminMainController(adminMainModel, mainView);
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

    class MinimizeButtonListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            view.setState(JFrame.ICONIFIED);
        }
    }

    class MaximizeButtonListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            if (isMaximized) {
                view.setExtendedState(JFrame.NORMAL);
                view.setSize(400, 300);
                view.setLocationRelativeTo(null);
            } else {
                view.setExtendedState(JFrame.MAXIMIZED_BOTH);
            }
            isMaximized = !isMaximized;
        }
    }

    class CloseButtonListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            System.exit(0);
        }
    }
}