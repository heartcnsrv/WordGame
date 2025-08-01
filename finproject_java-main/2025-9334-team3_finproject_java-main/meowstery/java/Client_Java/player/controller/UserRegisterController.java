package Client_Java.player.controller;

import Client_Java.player.model.UserRegisterModel;
import Client_Java.player.view.UserRegisterView;
import Server_Java.CORBA.PlayerCORBA;
import service.AlreadyExists;

import javax.swing.*;

/**
 * UserRegisterController - handles registration events from UserRegisterView via UserRegisterModel.
 */
public class UserRegisterController {
    private final UserRegisterView view;
    private final UserRegisterModel model;
    private final String[] orbArgs;

    /**
     * Constructor initializes the controller with CORBA connection, model and view
     * 
     * @param orbArgs Arguments for CORBA connection
     */
    public UserRegisterController(String[] orbArgs) {
        // Initialize CORBA client and get stub
        PlayerCORBA.getInstance(orbArgs);
        this.orbArgs = orbArgs;
        
        // Initialize model and view
        this.model = new UserRegisterModel();
        this.view = new UserRegisterView();
        
        // Attach handlers
        attachHandlers();
    }

    /**
     * Display the registration view
     */
    public void showRegister() {
        SwingUtilities.invokeLater(() -> view.setVisible(true));
    }

    /**
     * Connect all buttons to their respective handlers
     */
    private void attachHandlers() {
        view.getRegisterButton().addActionListener(e -> performRegistration());
        view.getBackButton().addActionListener(e -> handleBack());
    }

    /**
     * Handle back button click - return to login screen
     */
    private void handleBack() {
        view.dispose();
        SwingUtilities.invokeLater(() -> {
            UserLoginController loginController = new UserLoginController(orbArgs);
            loginController.showLogin();
        });
    }

    /**
     * Collect registration data, validate, and attempt to register the user
     */
    private void performRegistration() {
        String username = view.getUsername().trim();
        String password = view.getPassword().trim();
        String confirmPassword = view.getConfirmPassword().trim();

        // Validate input
        if (!model.validateRegistrationInput(username, password, confirmPassword)) {
            // Show appropriate error message
            if (username.isEmpty() || username.length() < 3) {
                JOptionPane.showMessageDialog(view,
                        "Username must be at least 3 characters long",
                        "Registration Error",
                        JOptionPane.ERROR_MESSAGE);
            } else if (password.isEmpty() || password.length() < 3) {
                JOptionPane.showMessageDialog(view,
                        "Password must be at least 3 characters long",
                        "Registration Error",
                        JOptionPane.ERROR_MESSAGE);
            } else if (!password.equals(confirmPassword)) {
                JOptionPane.showMessageDialog(view,
                        "Passwords do not match",
                        "Registration Error",
                        JOptionPane.ERROR_MESSAGE);
            }
            return;
        }

        // Attempt registration
        try {
            if (model.registerPlayer(username, password)) {
                JOptionPane.showMessageDialog(view,
                        "Registration successful! You can now log in.",
                        "Registration Complete",
                        JOptionPane.INFORMATION_MESSAGE);
                
                // Return to login screen
                handleBack();
            } else {
                JOptionPane.showMessageDialog(view,
                        "Registration failed. Please try again.",
                        "Registration Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        } catch (AlreadyExists ae) {
            JOptionPane.showMessageDialog(view,
                    "Username already exists. Please choose a different username.",
                    "Registration Error",
                    JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(view,
                    "Registration failed: " + ex.getMessage(),
                    "Registration Error",
                    JOptionPane.ERROR_MESSAGE);
            ex.printStackTrace();
        }
    }
}
