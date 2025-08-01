package Client_Java.player.model;

import Server_Java.CORBA.PlayerCORBA;
import service.LoginResult;
import service.LoginService;
import service.InvalidCredentials;
import service.AlreadyLoggedIn;

public class UserLoginModel {
    private String username;
    private String password;
    private String sessionId;
    private final PlayerCORBA corbaConnector;

    public UserLoginModel() {
        this.corbaConnector = PlayerCORBA.getInstance();
    }

    public boolean verifyPlayerCredentials(String username, String password) {
        try {
            LoginResult result = corbaConnector.getLoginService().loginPlayer(username, password);

            if (result.success) {
                corbaConnector.setCurrentPlayerUsername(username);
                this.username = username;
                this.password = password;
                this.sessionId = result.sessionId;
                System.out.println("Player logged in: " + username + ", sessionId: " + sessionId);
                return true;
            } else {
                System.out.println("Login failed for: " + username);
                return false;
            }
        } catch (InvalidCredentials ic) {
            System.err.println("Invalid credentials for: " + username);
            return false;
        } catch (AlreadyLoggedIn ali) {
            System.err.println("User is already logged in: " + username);
            return false;
        } catch (Exception e) {
            System.err.println("Error during login verification: " + e.getMessage());
            e.printStackTrace();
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

    public LoginService getLoginService() {
        return corbaConnector.getLoginService();
    }

    public String getSessionId() {
        return sessionId;
    }
}
