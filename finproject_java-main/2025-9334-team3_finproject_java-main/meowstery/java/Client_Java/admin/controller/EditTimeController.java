package Client_Java.admin.controller;

import Server_Java.implementations.AdminServiceImpl;

public class EditTimeController {
    private static AdminServiceImpl adminService = new AdminServiceImpl();
    
    // Get current matchmaking time from service
    public static short getMatchmakingTime() {
        try {
            return adminService.getWaitTime();
        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("Error fetching matchmaking time: " + e.getMessage());
            return 10; // Default value if there's an error
        }
    }
    
    // Update matchmaking time through service
    public static void updateMatchmakingTime(short newTime) throws Exception {
        if (newTime <= 0) {
            throw new Exception("Matchmaking time must be greater than 0");
        }
        
        if (newTime > 120) {
            throw new Exception("Matchmaking time should not exceed 120 seconds (2 minutes)");
        }
        
        try {
            adminService.updateWaitTime(newTime);
            System.out.println("Matchmaking time updated to: " + newTime + " seconds");
        } catch (Exception e) {
            e.printStackTrace();
            throw new Exception("Service error: " + e.getMessage());
        }
    }
    
    // Get current round time from service
    public static short getRoundTime() {
        try {
            short roundTime = adminService.getRoundTime();
            System.out.println("Retrieved round time from server: " + roundTime + " seconds");
            return roundTime;
        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("Error fetching round time: " + e.getMessage());
            return 30; // Default value if there's an error
        }
    }
    
    // Update round time through service
    public static void updateRoundTime(short newTime) throws Exception {
        if (newTime <= 0) {
            throw new Exception("Round time must be greater than 0");
        }
        
        if (newTime < 10) {
            throw new Exception("Round time must be at least 10 seconds");
        }
        
        if (newTime > 300) {
            throw new Exception("Round time must be at most 300 seconds (5 minutes)");
        }
        
        try {
            adminService.updateRoundTime(newTime);
            System.out.println("Round time updated to: " + newTime + " seconds");
        } catch (Exception e) {
            e.printStackTrace();
            throw new Exception("Service error: " + e.getMessage());
        }
    }
}
