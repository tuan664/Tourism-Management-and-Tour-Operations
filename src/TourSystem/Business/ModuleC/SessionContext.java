package TourSystem.Business.ModuleC;

import TourSystem.Domain.ModuleC.UserAccount;
import TourSystem.Domain.ModuleC.Role;

public class SessionContext {
    private static SessionContext instance;
    private UserAccount currentAccount;
    private Role currentRole;

    private SessionContext() {}

    public static synchronized SessionContext getInstance() {
        if (instance == null) {
            instance = new SessionContext();
        }
        return instance;
    }

    public void signIn(UserAccount account, Role role) {
        this.currentAccount = account;
        this.currentRole = role;
    }

    public void signOut() {
        this.currentAccount = null;
        this.currentRole = null;
    }

    public UserAccount getCurrentAccount() {
        return currentAccount;
    }

    public Role getCurrentRole() {
        return currentRole;
    }
}
