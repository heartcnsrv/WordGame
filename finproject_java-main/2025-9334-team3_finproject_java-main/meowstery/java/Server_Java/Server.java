package Server_Java;

import Server_Java.CORBA.ServerCORBA;
import Server_Java.dbobj.GameManagerDAO;
import Server_Java.dbobj.AdminServiceDAO;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.Enumeration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class Server {
    private static final int ORBD_PORT = 1050;
    private static ScheduledExecutorService scheduler;

    private static String getLocalIPAddress() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface iface = interfaces.nextElement();
                // Skip loopback and inactive interfaces
                if (iface.isLoopback() || !iface.isUp()) {
                    continue;
                }

                Enumeration<InetAddress> addresses = iface.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();
                    // Skip IPv6 addresses
                    if (addr.getHostAddress().contains(":")) {
                        continue;
                    }
                    return addr.getHostAddress();
                }
            }
        } catch (SocketException e) {
            System.err.println("Failed to get local IP address: " + e.getMessage());
        }
        return "localhost"; // Fallback to localhost if no suitable IP found
    }

    private static void startORBD(String host, int port) {
        try {
            // Kill any existing ORBD process
            try {
                Runtime.getRuntime().exec("taskkill /F /IM orbd.exe");
                Thread.sleep(1000); // Wait for process to be killed
            } catch (Exception e) {
                // Ignore errors if process doesn't exist
            }

            // Start ORBD daemon with binding to ALL interfaces
            String[] orbdCommand = {
                "orbd",
                "-ORBInitialHost", "0.0.0.0",  // Use 0.0.0.0 to bind to all interfaces
                "-ORBInitialPort", String.valueOf(port),
                "-defaultdb", "orb.db",
                "-serverPollingTime", "1000"
            };
            
            Process orbdProcess = Runtime.getRuntime().exec(orbdCommand);
            
            // Add shutdown hook to kill ORBD when server stops
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                orbdProcess.destroy();
            }));

            // Wait a bit for ORBD to start
            Thread.sleep(2000);
            
            System.out.println("ORBD started on " + host + ":" + port);
        } catch (Exception e) {
            System.err.println("Failed to start ORBD: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        try {
            // Get the local IP address
            String host = getLocalIPAddress();
            System.out.println("Server IP: " + host);
            
            // Start ORBD daemon
            startORBD(host, ORBD_PORT);

            // Initialize and start the server
            String[] orbArgs = {
                "-ORBInitialHost", host,
                "-ORBInitialPort", String.valueOf(ORBD_PORT)
            };
            
            ServerCORBA server = ServerCORBA.getInstance(orbArgs);
            System.out.println("Meowstery Server is running on " + host + ":" + ORBD_PORT);
            
            // Start the scheduled task for real-time session management
            startSessionScheduler();
            
            server.run();
            printAllNetworkInterfaces();
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            // Shutdown the scheduler when server stops
            if (scheduler != null) {
                scheduler.shutdown();
                try {
                    if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                        scheduler.shutdownNow();
                    }
                } catch (InterruptedException e) {
                    scheduler.shutdownNow();
                }
            }
        }
        System.out.println("Bye");
    }

    private static void printAllNetworkInterfaces() {
        try {
            System.out.println("Available network interfaces:");
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface iface = interfaces.nextElement();
                System.out.println("Interface: " + iface.getDisplayName() +
                        " (up: " + iface.isUp() +
                        ", loopback: " + iface.isLoopback() + ")");

                Enumeration<InetAddress> addresses = iface.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();
                    System.out.println("  Address: " + addr.getHostAddress());
                }
            }
        } catch (SocketException e) {
            e.printStackTrace();
        }
    }

    /**
     * Start the scheduled task that regularly checks WAITING sessions
     * and applies the admin-configured timeout to start games in real-time
     */
    private static void startSessionScheduler() {
        scheduler = Executors.newScheduledThreadPool(1);
        
        // Run every second to check WAITING sessions
        scheduler.scheduleAtFixedRate(() -> {
            try {
                // Get the current admin-configured wait time
                short waitTimeInSeconds = AdminServiceDAO.getWaitTime();
                if (waitTimeInSeconds <= 0) {
                    waitTimeInSeconds = 10; // Default to 10 seconds
                }
                
                // Check all WAITING sessions and set them to PLAYING if they meet the criteria
                checkAndStartWaitingSessions(waitTimeInSeconds);
                
            } catch (Exception e) {
                System.err.println("[Server] Error in session scheduler: " + e.getMessage());
            }
        }, 0, 1, TimeUnit.SECONDS); // Start immediately, then run every second
        
        System.out.println("[Server] Session scheduler started - checking WAITING sessions every second");
    }
    
    /**
     * Check all WAITING sessions and set them to PLAYING if they meet the criteria
     * Uses the admin-configured wait time instead of hard-coded values
     */
    private static void checkAndStartWaitingSessions(short waitTimeInSeconds) {
        try {
            // Query for WAITING sessions that have exceeded the configured wait time
            String selectExpiredWaiting = "SELECT sessionId FROM gameservice WHERE gameState = 'WAITING' AND TIMESTAMPDIFF(SECOND, startTime, CURRENT_TIMESTAMP) >= ?";
            
            try (java.sql.Connection conn = Server_Java.dbconnection.DBConnect.getConnection();
                 java.sql.PreparedStatement selectStmt = conn.prepareStatement(selectExpiredWaiting)) {
                
                selectStmt.setShort(1, waitTimeInSeconds);
                java.sql.ResultSet rs = selectStmt.executeQuery();
                
                while (rs.next()) {
                    String sessionId = rs.getString("sessionId");
                    // Try to set to PLAYING if ready (has at least 2 players)
                    GameManagerDAO.setSessionToPlayingIfReady(sessionId);
                }
            }
            
            // Also check for sessions that should be ended (no players or all offline)
            GameManagerDAO.cleanupOrphanedSessions();
            
        } catch (Exception e) {
            System.err.println("[Server] Error checking waiting sessions: " + e.getMessage());
        }
    }
}

