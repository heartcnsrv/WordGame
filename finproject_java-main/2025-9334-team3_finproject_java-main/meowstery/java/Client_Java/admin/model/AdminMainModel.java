package Client_Java.admin.model;

import java.time.LocalDateTime;
import Server_Java.CORBA.AdminCORBA;
import service.PlayerAccount;

/**
 * AdminMainModel - Stores admin-related state and business logic for the main admin dashboard.
 */
public class AdminMainModel {
    // Current admin username
    private String adminUsername;
    // Dashboard stats
    private int totalPlayers;
    private int totalGamesPlayed;
    private LocalDateTime lastLoginTime;

    public AdminMainModel() {
        // Initialize with default values
        this.adminUsername = "";
        this.totalPlayers = 0;
        this.totalGamesPlayed = 0;
        this.lastLoginTime = null;
    }

    // Username
    public String getAdminUsername() {
        return adminUsername;
    }
    public void setAdminUsername(String adminUsername) {
        this.adminUsername = adminUsername;
    }

    // Total players
    public int getTotalPlayers() {
        return totalPlayers;
    }
    public void setTotalPlayers(int totalPlayers) {
        this.totalPlayers = totalPlayers;
    }

    // Total games played
    public int getTotalGamesPlayed() {
        return totalGamesPlayed;
    }
    public void setTotalGamesPlayed(int totalGamesPlayed) {
        this.totalGamesPlayed = totalGamesPlayed;
    }

    // Method to refresh dashboard stats (fetch from CORBA/DB)
    public void refreshDashboardStats() {
        try {
            // Fetch all players
            PlayerAccount[] players = AdminCORBA.getInstance().getAdminService().searchPlayer("");
            this.totalPlayers = (players != null) ? players.length : 0;
            // Set last login time to now (placeholder)
            this.lastLoginTime = LocalDateTime.now();
        } catch (Exception e) {
            System.err.println("[AdminMainModel] Failed to refresh dashboard stats: " + e.getMessage());
            this.totalPlayers = 0;
            this.totalGamesPlayed = 0;
            this.lastLoginTime = null;
        }
    }
} 