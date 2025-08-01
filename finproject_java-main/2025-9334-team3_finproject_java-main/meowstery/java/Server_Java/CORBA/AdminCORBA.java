package Server_Java.CORBA;

import Server_Java.dbconnection.DBConnect;
import service.*;
import org.omg.CORBA.ORB;
import org.omg.CosNaming.NamingContextExt;
import org.omg.CosNaming.NamingContextExtHelper;

import java.sql.Connection;

public class AdminCORBA {
    private static AdminCORBA instance;
    private static Connection connection;

    private ORB orb;
    private NamingContextExt namingContext;

    // Service references
    private LoginService loginService;
    private GameService gameService;
    private AdminService adminService;
    private LeaderboardService leaderboardService;
    private WordService wordService;
    private GameManagerService gameManagerService;

    private AdminCORBA(String[] orbArgs) {
        try {
            // Initialize ORB
            orb = ORB.init(orbArgs, null);

            // Resolve naming service
            org.omg.CORBA.Object objRef = orb.resolve_initial_references("NameService");
            namingContext = NamingContextExtHelper.narrow(objRef);

            // Connect to services
            loginService = LoginServiceHelper.narrow(namingContext.resolve_str("LoginService"));
            gameService = GameServiceHelper.narrow(namingContext.resolve_str("GameService"));
            adminService = AdminServiceHelper.narrow(namingContext.resolve_str("AdminService"));
            leaderboardService = LeaderboardServiceHelper.narrow(namingContext.resolve_str("LeaderboardService"));
            wordService = WordServiceHelper.narrow(namingContext.resolve_str("WordService"));
            gameManagerService = GameManagerServiceHelper.narrow(namingContext.resolve_str("GameManagerService"));

            // Database connection
            connection = DBConnect.getConnection();

            System.out.println("AdminCORBA: Connected to all services.");
        } catch (Exception e) {
            System.err.println("AdminCORBA: Failed to connect to services.");
            e.printStackTrace();
        }
    }

    // First-time initializer
    public static AdminCORBA getInstance(String[] orbArgs) {
        if (instance == null) {
            synchronized (AdminCORBA.class) {
                if (instance == null) {
                    instance = new AdminCORBA(orbArgs);
                }
            }
        }
        return instance;
    }

    // Getter (after initialized)
    public static AdminCORBA getInstance() {
        if (instance == null) {
            throw new IllegalStateException("CORBA not initialized. Call getInstance(String[] args) first.");
        }
        return instance;
    }

    public Connection getDbConnection() {
        return connection;
    }

    private String currentAdminUsername;

    public String getCurrentAdminUsername() {
        return currentAdminUsername;
    }

    public void setCurrentAdminUsername(String username) {
        this.currentAdminUsername = username;
    }

    // Service accessors
    public LoginService getLoginService() {
        return loginService;
    }

    public GameService getGameService() {
        return gameService;
    }

    public AdminService getAdminService() {
        return adminService;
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
}
