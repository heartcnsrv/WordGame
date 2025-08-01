package Client_Java.player.model;

import Server_Java.CORBA.AdminCORBA;
import service.PlayerAccount;

import java.util.Arrays;
import java.util.Comparator;

public class LeaderboardModel {

    public PlayerAccount[] getTopPlayers(int limit) {
        try {
            // Get all players through CORBA
            AdminCORBA corba = AdminCORBA.getInstance();
            PlayerAccount[] allPlayers = corba.getAdminService().searchPlayer("");

            // Sort players by wins (descending)
            Arrays.sort(allPlayers, Comparator.comparing((PlayerAccount p) -> p.wins).reversed());

            // Return top N players (or all if fewer than N)
            int resultSize = Math.min(limit, allPlayers.length);
            PlayerAccount[] topPlayers = new PlayerAccount[resultSize];
            System.arraycopy(allPlayers, 0, topPlayers, 0, resultSize);

            return topPlayers;
        } catch (Exception e) {
            e.printStackTrace();
            return new PlayerAccount[0];
        }
    }
}