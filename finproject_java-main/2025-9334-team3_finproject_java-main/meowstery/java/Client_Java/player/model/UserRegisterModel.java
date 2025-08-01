package Client_Java.player.model;

import Server_Java.CORBA.AdminCORBA;
import service.AlreadyExists;

public class UserRegisterModel {
    private String username;
    private String password;
    private final AdminCORBA corbaConnector;

    public UserRegisterModel() {
        this.corbaConnector = AdminCORBA.getInstance();
    }

    /**
     * Attempts to register a new player with the provided credentials
     * 
     * @param username The username for the new player
     * @param password The password for the new player
     * @return true if registration was successful, false otherwise
     * @throws AlreadyExists if a player with the username already exists
     */
    public boolean registerPlayer(String username, String password) throws AlreadyExists {
        try {
            // Use the AdminService to create a new player
            corbaConnector.getAdminService().createPlayer(username, password);
            
            // Store the credentials in the model
            this.username = username;
            this.password = password;
            
            System.out.println("Player registered: " + username);
            return true;
        } catch (AlreadyExists ae) {
            System.err.println("Registration failed - username already exists: " + username);
            throw ae;
        } catch (Exception e) {
            System.err.println("Error during registration: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * Validates the registration input
     * 
     * @param username The username to validate
     * @param password The password to validate
     * @param confirmPassword The confirmation password to check against password
     * @return true if input is valid, false otherwise
     */
    public boolean validateRegistrationInput(String username, String password, String confirmPassword) {
        // Check if username and password meet minimum requirements
        boolean validUsername = username != null && !username.isEmpty() && username.length() >= 3;
        boolean validPassword = password != null && !password.isEmpty() && password.length() >= 3;
        
        // Check if passwords match
        boolean passwordsMatch = password != null && password.equals(confirmPassword);
        
        return validUsername && validPassword && passwordsMatch;
    }

    // Getters and setters
    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
