package TourSystem.Presentation;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Objects;

import TourSystem.Business.Contracts.IAuthorizationService;
import TourSystem.Business.Contracts.IBookingQueryService;
import TourSystem.Business.Contracts.IDepartureQueryService;
import TourSystem.Business.Contracts.IPaymentQueryService;
import TourSystem.Business.ModuleA.BookingQueryService;
import TourSystem.Business.ModuleA.BookingService;
import TourSystem.Business.ModuleA.CustomerService;
import TourSystem.Business.ModuleA.DestinationService;
import TourSystem.Business.ModuleA.IBookingService;
import TourSystem.Business.ModuleA.ICustomerService;
import TourSystem.Business.ModuleA.IDestinationService;
import TourSystem.Business.ModuleA.IPaymentGateway;
import TourSystem.Business.ModuleA.IPaymentService;
import TourSystem.Business.ModuleA.IPricingStrategy;
import TourSystem.Business.ModuleA.IRefundPolicy;
import TourSystem.Business.ModuleA.FullRefundPolicy;
import TourSystem.Business.ModuleA.MockPaymentGateway;
import TourSystem.Business.ModuleA.StandardPricingStrategy;
import TourSystem.Business.ModuleA.TieredRefundPolicy;
import TourSystem.Business.ModuleA.ITourService;
import TourSystem.Business.ModuleA.TourService;
import TourSystem.Business.ModuleA.PaymentService;
import TourSystem.Business.ModuleB.*;
import TourSystem.Business.ModuleD.BookingStatisticsService;
import TourSystem.Business.ModuleD.ProfitReportService;
import TourSystem.Business.ModuleD.RevenueReportService;
import TourSystem.Business.ModuleC.IAuthService;
import TourSystem.Business.ModuleC.IPasswordResetService;
import TourSystem.Business.ModuleC.AccessLogService;
import TourSystem.Business.ModuleC.AccountService;
import TourSystem.Business.ModuleC.AuthService;
import TourSystem.Business.ModuleC.AuthorizationService;
import TourSystem.Business.ModuleC.FileNotificationSender;
import TourSystem.Business.ModuleC.INotificationSender;
import TourSystem.Business.ModuleC.OTPGenerator;
import TourSystem.Business.ModuleC.PasswordPolicy;
import TourSystem.Business.ModuleC.PasswordResetService;
import TourSystem.Business.ModuleC.SessionContext;
import TourSystem.Data.AppConfig;
import TourSystem.Data.IRepository;
import TourSystem.Data.JsonFileRepository;
import TourSystem.Data.TravelServiceRepository;
import TourSystem.Domain.Enums.RoleType;
import TourSystem.Domain.ModuleA.Booking;
import TourSystem.Domain.ModuleA.Destination;
import TourSystem.Domain.ModuleA.PaymentTransaction;
import TourSystem.Domain.ModuleA.Tour;
import TourSystem.Domain.ModuleB.TourDeparture;
import TourSystem.Domain.ModuleB.*;
import TourSystem.Domain.ModuleC.AccessLog;
import TourSystem.Domain.ModuleC.Customer;
import TourSystem.Domain.ModuleC.PasswordResetToken;
import TourSystem.Domain.ModuleC.Permission;
import TourSystem.Domain.ModuleC.Role;
import TourSystem.Domain.ModuleC.UserAccount;

public class ServiceContainer {
    private final IAuthService authService;
    private final IPasswordResetService passwordResetService;
    private final ITourService tourService;
    private final IBookingService bookingService;
    private final IPaymentService paymentService;
    private final ICustomerService customerService;
    private final IDestinationService destinationService;
    private final IDepartureQueryService departureQueryService;
    private final IBookingQueryService bookingQueryService;
    private final IPaymentQueryService paymentQueryService;
    private final IAuthorizationService authorizationService;
    private final AuthorizationService adminAuthorizationService;
    private final AccountService accountService;
    private final AccessLogService accessLogService;
    private final IDepartureService departureService;
    private final OperationPlanService operationPlanService;
    private final GuideService guideService;
    private final GuideAssignmentService guideAssignmentService;
    private final VehicleService vehicleService;
    private final VehicleAssignmentService vehicleAssignmentService;
    private final PartnerService partnerService;
    private final ServiceCatalogService serviceCatalogService;
    private final ServiceReservationService serviceReservationService;
    private final IncidentService incidentService;
    private final TourProgressService tourProgressService;
    private final DepartureWorkflowService departureWorkflowService;
    private final RevenueReportService revenueReportService;
    private final BookingStatisticsService bookingStatisticsService;
    private final ProfitReportService profitReportService;
    private final AppConfig config;
    private final IRepository<Role> roleRepository;

    public ServiceContainer() {
        this(AppConfig.load("appsettings.json"));
    }

    public ServiceContainer(String configPath) {
        this(AppConfig.load(Objects.requireNonNull(configPath, "configPath")));
    }

    public ServiceContainer(AppConfig config) {
        this.config = Objects.requireNonNull(config, "config");
        Path dataDirectory = Paths.get(config.getDataDirectory());

        IRepository<Destination> destinationRepo =
                new JsonFileRepository<>(dataDirectory.resolve("destinations.json"), Destination.class);
        IRepository<Tour> tourRepo =
                new JsonFileRepository<>(dataDirectory.resolve("tours.json"), Tour.class);
        IRepository<Booking> bookingRepo =
                new JsonFileRepository<>(dataDirectory.resolve("bookings.json"), Booking.class);
        IRepository<PaymentTransaction> transactionRepo =
                new JsonFileRepository<>(dataDirectory.resolve("payment-transactions.json"), PaymentTransaction.class);
        IRepository<Customer> customerRepo =
                new JsonFileRepository<>(dataDirectory.resolve("customers.json"), Customer.class);
        IRepository<UserAccount> accountRepo =
                new JsonFileRepository<>(dataDirectory.resolve("accounts.json"), UserAccount.class);
        this.roleRepository =
                new JsonFileRepository<>(dataDirectory.resolve("roles.json"), Role.class);
        IRepository<Role> roleRepo = roleRepository;
        IRepository<Permission> permissionRepo =
                new JsonFileRepository<>(dataDirectory.resolve("permissions.json"), Permission.class);
        IRepository<AccessLog> accessLogRepo =
                new JsonFileRepository<>(dataDirectory.resolve("access-logs.json"), AccessLog.class);
        IRepository<PasswordResetToken> tokenRepo =
                new JsonFileRepository<>(dataDirectory.resolve("password-reset-tokens.json"), PasswordResetToken.class);
        IRepository<TourDeparture> departureRepo =
                new JsonFileRepository<>(dataDirectory.resolve("departures.json"), TourDeparture.class);
        IRepository<GuideAssignment> guideAssignmentRepo =
                new JsonFileRepository<>(dataDirectory.resolve("guide-assignments.json"), GuideAssignment.class);
        IRepository<TourGuide> guideRepo =
                new JsonFileRepository<>(dataDirectory.resolve("guides.json"), TourGuide.class);
        IRepository<OperationPlan> operationPlanRepo =
                new JsonFileRepository<>(dataDirectory.resolve("operation-plans.json"), OperationPlan.class);
        IRepository<Vehicle> vehicleRepo =
                new JsonFileRepository<>(dataDirectory.resolve("vehicles.json"), Vehicle.class);
        IRepository<VehicleAssignment> vehicleAssignmentRepo =
                new JsonFileRepository<>(dataDirectory.resolve("vehicle-assignments.json"), VehicleAssignment.class);
        IRepository<Partner> partnerRepo =
                new JsonFileRepository<>(dataDirectory.resolve("partners.json"), Partner.class);
        IRepository<LodgingService> lodgingRepo =
                new JsonFileRepository<>(dataDirectory.resolve("lodging-services.json"), LodgingService.class);
        IRepository<MealService> mealRepo =
                new JsonFileRepository<>(dataDirectory.resolve("meal-services.json"), MealService.class);
        IRepository<TransportService> transportRepo =
                new JsonFileRepository<>(dataDirectory.resolve("transport-services.json"), TransportService.class);
        IRepository<TravelService> travelServiceRepo =
                new TravelServiceRepository(lodgingRepo, mealRepo, transportRepo);
        IRepository<ServiceReservation> reservationRepo =
                new JsonFileRepository<>(dataDirectory.resolve("service-reservations.json"), ServiceReservation.class);
        IRepository<TourIncident> incidentRepo =
                new JsonFileRepository<>(dataDirectory.resolve("incidents.json"), TourIncident.class);
        IRepository<TourProgressLog> progressRepo =
                new JsonFileRepository<>(dataDirectory.resolve("tour-progress-logs.json"), TourProgressLog.class);

        ensureDefaultRoles(roleRepo, permissionRepo);

        this.destinationService = new DestinationService(destinationRepo);
        this.tourService = new TourService(tourRepo, destinationService);
        this.bookingQueryService = new BookingQueryService(bookingRepo);

        SessionContext session = SessionContext.getInstance();
        AccessLogService accessLogService = new AccessLogService(accessLogRepo);
        this.accessLogService = accessLogService;
        this.accountService = new AccountService(accountRepo);
        AuthorizationService authorization = new AuthorizationService(accountRepo, roleRepo, session);
        this.adminAuthorizationService = authorization;
        this.authorizationService = authorization;
        GuideService guides = new GuideService(guideRepo, authorization);
        VehicleService vehicles = new VehicleService(vehicleRepo, authorization);
        DepartureService departureQuery = new DepartureService(departureRepo, bookingQueryService, authorization);
        GuideAssignmentService guideAssignments =
                new GuideAssignmentService(guideAssignmentRepo, guides, departureQuery, authorization);
        VehicleAssignmentService vehicleAssignments = new VehicleAssignmentService(
                vehicleAssignmentRepo, vehicles, departureQuery, bookingQueryService, authorization);
        DepartureService departures = new DepartureService(
                departureRepo, bookingQueryService, authorization, guideAssignments, vehicleAssignments);
        this.departureService = departures;
        this.departureQueryService = departures;

        PartnerService partners = new PartnerService(partnerRepo, authorization);
        ServiceCatalogService catalog = new ServiceCatalogService(travelServiceRepo, partners, authorization);
        ServiceReservationService reservations = new ServiceReservationService(reservationRepo, catalog, authorization);
        OperationPlanService plans = new OperationPlanService(
                operationPlanRepo, bookingQueryService, departures, 15, 40, authorization);
        IncidentService incidents = new IncidentService(incidentRepo, departureRepo, guideAssignments, authorization);
        ReadinessService readiness = new ReadinessService(departures, bookingQueryService, operationPlanRepo,
                guideAssignments, vehicleAssignments, reservations, authorization);
        DepartureEventPublisher eventPublisher = new DepartureEventPublisher();
        eventPublisher.subscribe(new ResourceReleaseListener(guideAssignments, vehicleAssignments, reservations));
        DepartureWorkflowService workflow = new DepartureWorkflowService(
                departureRepo, eventPublisher, readiness, incidents, authorization);
        TourProgressService progress = new TourProgressService(progressRepo, departureRepo,
                guideAssignments, authorization);

        this.operationPlanService = plans;
        this.guideService = guides;
        this.guideAssignmentService = guideAssignments;
        this.vehicleService = vehicles;
        this.vehicleAssignmentService = vehicleAssignments;
        this.partnerService = partners;
        this.serviceCatalogService = catalog;
        this.serviceReservationService = reservations;
        this.incidentService = incidents;
        this.tourProgressService = progress;
        this.departureWorkflowService = workflow;

        IPricingStrategy pricingStrategy = new StandardPricingStrategy();
        IPaymentGateway gateway = new MockPaymentGateway(1.0);
        IRefundPolicy refundPolicy = config.getRefundTiers().isEmpty()
                ? new FullRefundPolicy()
                : new TieredRefundPolicy(config);
        PaymentService payment = new PaymentService(
                transactionRepo, bookingRepo, gateway, refundPolicy);
        this.paymentService = payment;
        this.paymentQueryService = payment;

        this.bookingService = new BookingService(
                bookingRepo, tourRepo, departureQueryService, paymentQueryService,
                pricingStrategy, config);
        this.customerService = new CustomerService(customerRepo, bookingQueryService);

        this.revenueReportService = new RevenueReportService(
                bookingQueryService, paymentQueryService, departureQueryService, authorization);
        this.bookingStatisticsService = new BookingStatisticsService(bookingQueryService, authorization);
        this.profitReportService = new ProfitReportService(
                reservations, paymentQueryService, bookingQueryService, authorization);

        PasswordPolicy passwordPolicy =
                new PasswordPolicy(config.getPasswordMinLength(), true);
        this.authService = new AuthService(
                accountRepo, customerRepo, roleRepo, accessLogService,
                passwordPolicy, session);
        INotificationSender notificationSender = new FileNotificationSender(config);
        this.passwordResetService = new PasswordResetService(
                accountRepo, tokenRepo, notificationSender,
                new OTPGenerator(config.getResetCodeLength()),
                passwordPolicy, accessLogService, config);
    }

    private static void ensureDefaultRoles(IRepository<Role> roleRepo, IRepository<Permission> permissionRepo) {
        for (RoleType type : RoleType.values()) {
            if (!roleRepo.Find(role -> role.getName() == type).isEmpty()) continue;
            Role role = new Role(type);
            for (String code : defaultPermissions(type)) {
                Permission permission = permissionRepo.Find(p -> p.getCode().equalsIgnoreCase(code))
                        .stream().findFirst().orElseGet(() -> {
                            Permission created = new Permission(code, code.replace('_', ' ').toLowerCase());
                            permissionRepo.Add(created);
                            return created;
                        });
                role.GrantPermission(permission);
            }
            roleRepo.Add(role);
        }
    }

    private static java.util.List<String> defaultPermissions(RoleType type) {
        return switch (type) {
            case CUSTOMER -> java.util.List.of("TOUR_VIEW");
            case GUIDE -> java.util.List.of("TOUR_PROGRESS_UPDATE", "INCIDENT_REPORT");
            case OPERATOR -> java.util.List.of("DEPARTURE_MANAGE", "PLAN_MANAGE", "GUIDE_ASSIGN", "GUIDE_MANAGE",
                    "VEHICLE_ASSIGN", "VEHICLE_MANAGE", "PARTNER_MANAGE", "SERVICE_RESERVE", "INCIDENT_MANAGE");
            case ADMIN -> java.util.List.of("TOUR_VIEW", "ACCOUNT_VIEW", "ACCOUNT_MANAGE", "ACCOUNT_ASSIGN_ROLE",
                    "ACCESS_LOG_VIEW", "REPORT_VIEW", "DEPARTURE_MANAGE", "PLAN_MANAGE", "GUIDE_ASSIGN",
                    "GUIDE_MANAGE", "VEHICLE_ASSIGN", "VEHICLE_MANAGE", "PARTNER_MANAGE", "SERVICE_RESERVE",
                    "INCIDENT_MANAGE");
        };
    }

    // ===== Getter gốc (giữ nguyên cho code của Tuấn) =====
    public IAuthService getAuthService() { return authService; }
    public IPasswordResetService getPasswordResetService() { return passwordResetService; }
    public ITourService getTourService() { return tourService; }
    public IBookingService getBookingService() { return bookingService; }
    public IPaymentService getPaymentService() { return paymentService; }
    public ICustomerService getCustomerService() { return customerService; }
    public IDestinationService getDestinationService() { return destinationService; }
    public IDepartureQueryService getDepartureQueryService() { return departureQueryService; }
    public IBookingQueryService getBookingQueryService() { return bookingQueryService; }
    public IPaymentQueryService getPaymentQueryService() { return paymentQueryService; }
    public IAuthorizationService getAuthorizationService() { return authorizationService; }
    public AccountService getAccountService() { return accountService; }
    public AuthorizationService getAdminAuthorizationService() { return adminAuthorizationService; }
    public AccessLogService getAccessLogService() { return accessLogService; }
    public IDepartureService getDepartureService() { return departureService; }
    public OperationPlanService getOperationPlanService() { return operationPlanService; }
    public GuideService getGuideService() { return guideService; }
    public GuideAssignmentService getGuideAssignmentService() { return guideAssignmentService; }
    public VehicleService getVehicleService() { return vehicleService; }
    public VehicleAssignmentService getVehicleAssignmentService() { return vehicleAssignmentService; }
    public PartnerService getPartnerService() { return partnerService; }
    public ServiceCatalogService getServiceCatalogService() { return serviceCatalogService; }
    public ServiceReservationService getServiceReservationService() { return serviceReservationService; }
    public IncidentService getIncidentService() { return incidentService; }
    public TourProgressService getTourProgressService() { return tourProgressService; }
    public DepartureWorkflowService getDepartureWorkflowService() { return departureWorkflowService; }
    public RevenueReportService getRevenueReportService() { return revenueReportService; }
    public BookingStatisticsService getBookingStatisticsService() { return bookingStatisticsService; }
    public ProfitReportService getProfitReportService() { return profitReportService; }
    public AppConfig getConfig() { return config; }
    public Role getRole(RoleType type) {
        return roleRepository.Find(role -> role.getName() == type).stream().findFirst()
                .orElseThrow(() -> new IllegalStateException("Chưa cấu hình vai trò " + type));
    }
    public java.util.List<Role> getRoles() { return roleRepository.GetAll(); }

    // ===== Alias ngắn cho lớp Console (MainConsole, LoginConsole, CustomerConsole) =====
    public IAuthService auth() { return authService; }
    public IPasswordResetService passwordReset() { return passwordResetService; }
    public ITourService tours() { return tourService; }
    public IBookingService bookings() { return bookingService; }
    public IPaymentService payments() { return paymentService; }
    public ICustomerService customers() { return customerService; }
    public IDestinationService destinations() { return destinationService; }
    public AccountService accounts() { return accountService; }
    public AuthorizationService adminAuthorization() { return adminAuthorizationService; }
    public AccessLogService accessLogs() { return accessLogService; }
    public IDepartureService departures() { return departureService; }
    public OperationPlanService operationPlans() { return operationPlanService; }
    public GuideService guides() { return guideService; }
    public GuideAssignmentService guideAssignments() { return guideAssignmentService; }
    public VehicleService vehicles() { return vehicleService; }
    public VehicleAssignmentService vehicleAssignments() { return vehicleAssignmentService; }
    public PartnerService partners() { return partnerService; }
    public ServiceCatalogService serviceCatalog() { return serviceCatalogService; }
    public ServiceReservationService serviceReservations() { return serviceReservationService; }
    public IncidentService incidents() { return incidentService; }
    public TourProgressService tourProgress() { return tourProgressService; }
    public DepartureWorkflowService departureWorkflow() { return departureWorkflowService; }
    public RevenueReportService revenueReports() { return revenueReportService; }
    public BookingStatisticsService bookingStatistics() { return bookingStatisticsService; }
    public ProfitReportService profitReports() { return profitReportService; }
}
