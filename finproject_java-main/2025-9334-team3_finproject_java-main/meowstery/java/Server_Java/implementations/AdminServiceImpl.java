package Server_Java.implementations;

import service.AdminServicePOA;
import service.PlayerAccount;

import Server_Java.dbobj.AdminServiceDAO;
import service.*;

public class AdminServiceImpl extends AdminServicePOA {
    private final AdminServiceDAO adminServiceDAO = new AdminServiceDAO();

    @Override
    public void createPlayer(String username, String password) throws AlreadyExists {
        AdminServiceDAO.createPlayer(username, password);
    }

    @Override
    public void removePlayer(String username) throws NotFound {
        AdminServiceDAO.removePlayer(username);
    }

    @Override
    public void updatePlayer(String oldUsername, String newUsername, String newPassword)
            throws NotFound, AlreadyExists {
        AdminServiceDAO.updatePlayer(oldUsername, newUsername, newPassword);
    }

    @Override
    public PlayerAccount[] searchPlayer(String keyword) {
        return AdminServiceDAO.searchPlayer(keyword);
    }

    @Override
    public void updateWaitTime(short seconds) {
        boolean success = adminServiceDAO.updateWaitTime(seconds);
        if (success) {
            AdminServiceDAO.resetWaitingSessionsStartTime();
        }
    }

    @Override
    public void updateRoundTime(short seconds) {
        boolean success = adminServiceDAO.updateRoundTime(seconds);
    }

    @Override
    public short getWaitTime() {
        return adminServiceDAO.getWaitTime();
    }

    @Override
    public short getRoundTime() {
        return adminServiceDAO.getRoundTime();
    }
}
