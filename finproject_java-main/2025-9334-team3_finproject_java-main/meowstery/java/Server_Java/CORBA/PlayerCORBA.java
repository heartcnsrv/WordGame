package Server_Java.CORBA;

import Server_Java.dbconnection.DBConnect;
import service.*;
import org.omg.CORBA.ORB;
import org.omg.CosNaming.NamingContextExt;
import org.omg.CosNaming.NamingContextExtHelper;

import java.sql.Connection;

public class PlayerCORBA {
    private static PlayerCORBA instance;
    private static Connection connection;
    private static String[] savedArgs; // Store the ORB args for reinitialization

    private ORB orb;
    private NamingContextExt namingContext;

    // Service references
    private LoginService loginService;
    private GameService gameService;
    private LeaderboardService leaderboardService;
    private WordService wordService;
    private GameManagerService gameManagerService;

    private PlayerCORBA(String[] orbArgs) {
        savedArgs = orbArgs; // Save args for possible reinitialization
        initializeServices(orbArgs);
    }
    
    /**
     * Initialize or reinitialize all CORBA services
     */
    private void initializeServices(String[] orbArgs) {
        try {
            // Initialize ORB
            orb = ORB.init(orbArgs, null);

            // Resolve naming service
            org.omg.CORBA.Object objRef = orb.resolve_initial_references("NameService");
            namingContext = NamingContextExtHelper.narrow(objRef);

            // Connect to services
            loginService = LoginServiceHelper.narrow(namingContext.resolve_str("LoginService"));
            gameService = GameServiceHelper.narrow(namingContext.resolve_str("GameService"));
            leaderboardService = LeaderboardServiceHelper.narrow(namingContext.resolve_str("LeaderboardService"));
            wordService = WordServiceHelper.narrow(namingContext.resolve_str("WordService"));
            gameManagerService = GameManagerServiceHelper.narrow(namingContext.resolve_str("GameManagerService"));

            // Database connection
            if (connection == null || connection.isClosed()) {
                connection = DBConnect.getConnection();
            }

            System.out.println("PlayerCORBA: Connected to all services successfully.");
        } catch (Exception e) {
            System.err.println("PlayerCORBA: Failed to connect to services: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Reinitialize CORBA connections in case of errors
     * This will reconnect to all services using the saved args
     */
    public synchronized void reinitialize() throws Exception {
        System.out.println("PlayerCORBA: Reinitializing CORBA connections...");
        try {
            // Clean up existing resources if needed
            try {
                if (orb != null) {
                    // Try to release resources if possible
                    System.out.println("PlayerCORBA: Releasing old ORB resources");
                }
            } catch (Exception e) {
                System.err.println("PlayerCORBA: Error releasing old resources: " + e.getMessage());
            }
            
            // Reinitialize everything
            initializeServices(savedArgs);
            
            // Verify connections
            if (gameManagerService == null || loginService == null) {
                throw new Exception("Failed to reconnect to required services");
            }
            
            System.out.println("PlayerCORBA: Reinitialization successful");
        } catch (Exception e) {
            System.err.println("PlayerCORBA: Reinitialization failed: " + e.getMessage());
            throw new Exception("Failed to reinitialize CORBA: " + e.getMessage());
        }
    }

    // First-time initializer
    public static PlayerCORBA getInstance(String[] orbArgs) {
        if (instance == null) {
            synchronized (PlayerCORBA.class) {
                if (instance == null) {
                    instance = new PlayerCORBA(orbArgs);
                }
            }
        }
        return instance;
    }

    // Getter (after initialized)
    public static PlayerCORBA getInstance() {
        if (instance == null) {
            throw new IllegalStateException("CORBA not initialized. Call getInstance(String[] args) first.");
        }
        return instance;
    }

    public Connection getDbConnection() {
        return connection;
    }

    private String currentPlayerUsername;

    public String getCurrentPlayerUsername() {
        return currentPlayerUsername;
    }

    public void setCurrentPlayerUsername(String username) {
        this.currentPlayerUsername = username;
    }

    // Service accessors
    public LoginService getLoginService() {
        return loginService;
    }

    public GameService getGameService() {
        return gameService;
    }

    public LeaderboardService getLeaderboardService() {
        return leaderboardService;
    }

    public WordService getWordService() {
        return wordService;
    }

    public GameManagerService getGameManagerService() {
        return gameManagerService;
    }

    /**
     * Safely shutdown and release CORBA resources
     */
    public synchronized void shutdown() {
        System.out.println("PlayerCORBA: Performing safe shutdown of CORBA resources");
        try {
            // Clear all service references 
            gameManagerService = null;
            gameService = null;
            leaderboardService = null;
            loginService = null;
            wordService = null;
            
            // Try to shut down ORB if possible
            if (orb != null) {
                try {
                    // Just release references, don't destroy the ORB as it might be shared
                    System.out.println("PlayerCORBA: Releasing service references");
                } catch (Exception e) {
                    System.err.println("PlayerCORBA: Error during reference cleanup: " + e.getMessage());
                }
            }
            
            namingContext = null;
            
            // Request garbage collection
            System.gc();
            
        } catch (Exception e) {
            System.err.println("PlayerCORBA: Error during shutdown: " + e.getMessage());
        }
    }

    /**
     * Force a complete recreation of the CORBA instance
     * This will destroy the current instance and create a new one
     */
    public static synchronized PlayerCORBA recreateInstance(String[] orbArgs) throws Exception {
        System.out.println("PlayerCORBA: Completely recreating CORBA instance");
        
        // First try to clean up existing instance if it exists
        if (instance != null) {
            try {
                // Clear all references
                instance.gameManagerService = null;
                instance.gameService = null;
                instance.leaderboardService = null;
                instance.loginService = null;
                instance.wordService = null;
                
                // Try to shut down ORB if possible
                if (instance.orb != null) {
                    try {
                        instance.orb.shutdown(true);
                        instance.orb.destroy();
                    } catch (Exception e) {
                        System.err.println("PlayerCORBA: Error shutting down ORB: " + e.getMessage());
                    }
                    instance.orb = null;
                }
                
                instance.namingContext = null;
                
                // Force a GC to clean up CORBA references
                System.gc();
                
                // Add a small delay to allow GC to run
                Thread.sleep(1000);
                
            } catch (Exception e) {
                System.err.println("PlayerCORBA: Error cleaning up old instance: " + e.getMessage());
            }
        }
        
        // Nullify the instance
        instance = null;
        
        // Force another GC
        System.gc();
        Thread.sleep(500);
        
        // Create a new instance
        instance = new PlayerCORBA(orbArgs);
        
        // Verify that the new instance is working
        if (instance.gameManagerService == null) {
            throw new Exception("Failed to initialize GameManagerService in new CORBA instance");
        }
        
        return instance;
    }
}
