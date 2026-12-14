package TourSystem.Presentation;

import TourSystem.Business.ModuleC.SessionContext;
import TourSystem.Domain.Enums.RoleType;
import TourSystem.Domain.ModuleC.Role;
import TourSystem.Domain.ModuleC.UserAccount;

public class MainConsole {
    private final ServiceContainer container;
    private final ConsoleIO io;

    public MainConsole() {
        this(new ServiceContainer(), new ConsoleIO());
    }

    public MainConsole(ServiceContainer container, ConsoleIO io) {
        this.container = container;
        this.io = io;
    }

    public void run() {
        LoginConsole loginConsole = new LoginConsole(io, container.auth(), container.passwordReset());

        while (true) {
            UserAccount account = loginConsole.showLogin();
            if (account == null) return;

            Role currentRole = SessionContext.getInstance().getCurrentRole();
            if (currentRole == null) {
                System.out.println("Phiên đăng nhập không có vai trò hợp lệ.");
                container.auth().Logout();
                continue;
            }

            try {
                RoleType roleType = currentRole.getName();
                switch (roleType) {
                    case CUSTOMER -> new CustomerConsole(io, account, container.tours(), container.bookings(),
                            container.payments(), container.customers()).showMenu();
                    case ADMIN -> new AdminConsole(io, container.accounts(), container.adminAuthorization(),
                            container.accessLogs(), new ReportConsole(io, container.revenueReports(),
                                    container.bookingStatistics(), container.profitReports())).showMenu();
                    case OPERATOR -> new OperatorConsole(container.departures(), container.operationPlans(),
                            container.guides(), container.guideAssignments(), container.vehicles(),
                            container.vehicleAssignments(), container.partners(), container.serviceCatalog(),
                            container.serviceReservations(), container.incidents(), container.departureWorkflow(), io)
                            .showMenu();
                    case GUIDE -> new GuideConsole(io, account, container.tourProgress(), container.incidents())
                            .showMenu();
                }
            } finally {
                container.auth().Logout();
            }
        }
    }
}
