package Client_Java.admin.controller;

import Server_Java.CORBA.AdminCORBA;
import service.AlreadyExists;

import javax.swing.*;
import java.awt.*;

public class CreatePlayerController {

    private JTextField usernameField;
    private JPasswordField passwordField;

    public CreatePlayerController(JTextField usernameField, JPasswordField passwordField) {
        this.usernameField = usernameField;
        this.passwordField = passwordField;
    }

    public void addCreatePlayerButtonListener(JButton createPlayerButton) {
        createPlayerButton.addActionListener(e -> {
            String username = usernameField.getText().trim();
            String password = new String(passwordField.getPassword()).trim();

            if (validateInput(username, password)) {
                try {
                    // Use CORBA service instead of direct DAO call
                    AdminCORBA corba = AdminCORBA.getInstance();
                    corba.getAdminService().createPlayer(username, password);

                    // Show success message
                    JOptionPane.showMessageDialog(createPlayerButton,
                            "Player created successfully!",
                            "Success",
                            JOptionPane.INFORMATION_MESSAGE);

                    // Close current window
                    Window currentWindow = SwingUtilities.getWindowAncestor(createPlayerButton);
                    if (currentWindow != null) {
                        currentWindow.dispose();
                    }

                } catch (AlreadyExists ex) {
                    JOptionPane.showMessageDialog(createPlayerButton,
                            "Player already exists: " + ex.getMessage(),
                            "Error",
                            JOptionPane.ERROR_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(createPlayerButton,
                            "An error occurred while creating the player: " + ex.getMessage(),
                            "Error",
                            JOptionPane.ERROR_MESSAGE);
                    ex.printStackTrace();
                }
            } else {
                JOptionPane.showMessageDialog(createPlayerButton,
                        "Username and password cannot be empty and must be at least 3 characters long.",
                        "Input Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private boolean validateInput(String username, String password) {
        return username != null &&
                !username.isEmpty() &&
                username.length() >= 3 &&
                password != null &&
                !password.isEmpty() &&
                password.length() >= 3;
    }
}