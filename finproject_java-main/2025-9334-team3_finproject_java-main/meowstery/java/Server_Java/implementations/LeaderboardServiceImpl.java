package Server_Java.implementations;

import Server_Java.dbconnection.DBConnect;
import service.LeaderboardServicePOA;
import service.PlayerAccount;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class LeaderboardServiceImpl extends LeaderboardServicePOA {

    @Override
    public PlayerAccount[] getTopPlayers() {
        String query = "SELECT * FROM PlayerAccount ORDER BY wins DESC LIMIT 10";
        List<PlayerAccount> topPlayers = new ArrayList<>();

        try (Connection conn = DBConnect.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                PlayerAccount player = new PlayerAccount();
                player.playerId = rs.getInt("playerId");
                player.username = rs.getString("username");
                player.password = rs.getString("password");
                player.wins = rs.getShort("wins");
                player.isLoggedIn = rs.getBoolean("isLoggedIn");
                topPlayers.add(player);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return topPlayers.toArray(new PlayerAccount[0]);
    }

    @Override
    public void incrementWins(String username) {
        String query = "UPDATE PlayerAccount SET wins = wins + 1 WHERE username = ?";

        try (Connection conn = DBConnect.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {

            stmt.setString(1, username);
            stmt.executeUpdate();

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
