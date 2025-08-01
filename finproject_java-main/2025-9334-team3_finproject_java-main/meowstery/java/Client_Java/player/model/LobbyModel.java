package Client_Java.player.model;

/**
 * LobbyModel - Stores data related to the lobby state
 * The controller will handle the logic for interacting with the GameManagerService
 */
public class LobbyModel {
    private String username;
    private String gameSessionId;
    private boolean isWaiting;
    
    public LobbyModel(String username) {
        this.username = username;
        this.isWaiting = false;
        this.gameSessionId = null;
    }
    
    // Getters and setters
    public String getUsername() {
        return username;
    }
    
    /**
     * Set the username for this lobby model
     * @param username The new username to set
     */
    public void setUsername(String username) {
        this.username = username;
    }
    
    public String getGameSessionId() {
        return gameSessionId;
    }
    
    public void setGameSessionId(String gameSessionId) {
        this.gameSessionId = gameSessionId;
    }
    
    public boolean isWaiting() {
        return isWaiting;
    }
    
    public void setWaiting(boolean waiting) {
        isWaiting = waiting;
    }
}
