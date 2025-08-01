package Client_Java.admin.model;

import Server_Java.CORBA.AdminCORBA;
import service.InvalidCredentials;
import service.AlreadyLoggedIn;
import service.LoginResult;

public class AdminLoginModel {
    private String username;
    private String password;
    private String sessionId;

    private final AdminCORBA corbaConnector;

    public AdminLoginModel() {
        this.corbaConnector = AdminCORBA.getInstance();
    };

    public boolean verifyAdminCredentials(String username, String password) {
        try {
            LoginResult result = corbaConnector.getLoginService().loginAdmin(username, password);

            if (result.success) {
                corbaConnector.setCurrentAdminUsername(username);
                this.username = username;
                this.password = password;
                this.sessionId = result.sessionId;
                System.out.println("Admin logged in: " + username + ", sessionId: " + sessionId);
                return true;
            } else {
                System.out.println("Login failed for: " + username);
                return false;
            }
        } catch (InvalidCredentials hehe) {
            System.err.println("Error during login verification.");
            hehe.printStackTrace();
            return false;
        } catch (AlreadyLoggedIn e) {
            System.err.println("User is already logged in.");
            return false;
        }
    }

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

    public String getSessionId() {
        return sessionId;
    }
}