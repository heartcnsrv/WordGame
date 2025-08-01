package Server_Java.CORBA;

import service.*;
import org.omg.CORBA.ORB;
import org.omg.CosNaming.NamingContextExt;
import org.omg.CosNaming.NamingContextExtHelper;
import org.omg.PortableServer.POA;
import org.omg.PortableServer.POAHelper;
import Server_Java.implementations.*;

public class ServerCORBA {
    private static ServerCORBA instance;

    private ORB orb;
    private NamingContextExt namingContext;

    // Service references
    private LoginService loginService;
    private GameService gameService;
    private AdminService adminService;
    private LeaderboardService leaderboardService;
    private WordService wordService;
    private GameManagerService gameManagerService;

    private ServerCORBA(String[] orbArgs) {
        try {
            // Initialize ORB
            orb = ORB.init(orbArgs, null);

            // Get reference to RootPOA and activate the POAManager
            POA rootPOA = POAHelper.narrow(orb.resolve_initial_references("RootPOA"));
            rootPOA.the_POAManager().activate();

            // Resolve naming service
            org.omg.CORBA.Object objRef = orb.resolve_initial_references("NameService");
            namingContext = NamingContextExtHelper.narrow(objRef);

            // Instantiate implementations
            LoginServiceImpl loginImpl = new LoginServiceImpl();
            AdminServiceImpl adminServiceImpl = new AdminServiceImpl();
            GameServiceImpl gameServiceImpl = new GameServiceImpl();
            GameManagerServiceImpl gameManagerServiceImpl = new GameManagerServiceImpl();
            WordServiceImpl wordServiceImpl = new WordServiceImpl();
            LeaderboardServiceImpl leaderboardServiceImpl = new LeaderboardServiceImpl();

            // Register with POA
            org.omg.CORBA.Object loginRef = rootPOA.servant_to_reference(loginImpl);
            org.omg.CORBA.Object adminRef = rootPOA.servant_to_reference(adminServiceImpl);
            org.omg.CORBA.Object gameRef = rootPOA.servant_to_reference(gameServiceImpl);
            org.omg.CORBA.Object gameManagerRef = rootPOA.servant_to_reference(gameManagerServiceImpl);
            org.omg.CORBA.Object wordRef = rootPOA.servant_to_reference(wordServiceImpl);
            org.omg.CORBA.Object leaderboardRef = rootPOA.servant_to_reference(leaderboardServiceImpl);

            // Narrow references
            loginService = LoginServiceHelper.narrow(loginRef);
            adminService = AdminServiceHelper.narrow(adminRef);
            gameService = GameServiceHelper.narrow(gameRef);
            gameManagerService = GameManagerServiceHelper.narrow(gameManagerRef);
            wordService = WordServiceHelper.narrow(wordRef);
            leaderboardService = LeaderboardServiceHelper.narrow(leaderboardRef);

            // Bind the services
            namingContext.rebind(namingContext.to_name("LoginService"), loginService);
            namingContext.rebind(namingContext.to_name("AdminService"), adminService);
            namingContext.rebind(namingContext.to_name("GameService"), gameService);
            namingContext.rebind(namingContext.to_name("GameManagerService"), gameManagerService);
            namingContext.rebind(namingContext.to_name("WordService"), wordService);
            namingContext.rebind(namingContext.to_name("LeaderboardService"), leaderboardService);

            System.out.println("ServerCORBA: All services registered and bound.");
        } catch (Exception e) {
            System.err.println("ServerCORBA: Failed to initialize services.");
            e.printStackTrace();
        }
    }

    // First-time initializer
    public static ServerCORBA getInstance(String[] orbArgs) {
        if (instance == null) {
            synchronized (ServerCORBA.class) {
                if (instance == null) {
                    instance = new ServerCORBA(orbArgs);
                }
            }
        }
        return instance;
    }

    // Getter (after initialized)
    public static ServerCORBA getInstance() {
        if (instance == null) {
            throw new IllegalStateException("CORBA not initialized. Call getInstance(String[] args) first.");
        }
        return instance;
    }

    public void run() {
        if (orb != null) {
            orb.run();
        }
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