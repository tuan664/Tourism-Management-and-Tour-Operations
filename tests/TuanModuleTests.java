import TourSystem.Business.Contracts.*;
import TourSystem.Business.ModuleB.*;
import TourSystem.Business.ModuleD.*;
import TourSystem.Data.InMemoryRepository;
import TourSystem.Domain.Enums.*;
import TourSystem.Domain.ModuleA.*;
import TourSystem.Domain.ModuleB.*;
import TourSystem.Domain.ModuleD.*;
import TourSystem.Exceptions.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

public final class TuanModuleTests {
    private static int passed;
    private static final IAuthorizationService AUTH = new IAuthorizationService() {
        @Override public void ensurePermission(String permissionCode) { }
        @Override public boolean isCurrentPerson(String personId) { return true; }
    };
    private static final LocalDate START = LocalDate.now().plusDays(20);
    private static final LocalDate END = START.plusDays(2);
    TuanModuleTests() { }

    void allTourOperationsAndReportAssertionsPass() {
        passed = 0;
        main(new String[0]);
    }

    public static void main(String[] args) {
        testStatePatternAndTransitions();
        testAvailableSeats();
        testDepartureMinimumUsesConfirmedPassengers();
        testGuideConflict();
        testGuideReplacementAfterReadyIsBlocked();
        testDepartureScheduleChangeGuard();
        testVehicleConflictAndCapacity();
        testOperationPlan();
        testOperationPlanRefreshRequiresUpdatedServiceNeeds();
        testFactoryMethodAndReservationSnapshot();
        testSameDayLodgingReservationIsRejected();
        testReadinessGate();
        testReadinessUsesConfirmedPassengers();
        testIncidentBlocksCompletion();
        testObserverReleasesResources();
        testObserverRetryAfterFailure();
        testPostponementNotifiesAndReschedules();
        testProgressAuthorization();
        testAuthorizationAndObserverResilience();
        testRevenueReport();
        testBookingStatistics();
        testProfitReportCostRule();
        System.out.println("Passed " + passed + " assertions.");
    }

    private static void testStatePatternAndTransitions() {
        TourDeparture d = departure(10, 2);
        eq(DepartureStatus.SCHEDULED, d.getStatus(), "departure starts scheduled");
        d.transitionTo(DepartureStatus.PLANNING);
        d.transitionTo(DepartureStatus.READY);
        d.transitionTo(DepartureStatus.IN_PROGRESS);
        d.transitionTo(DepartureStatus.COMPLETED);
        eq(DepartureStatus.COMPLETED, d.getStatus(), "valid state transitions succeed");
        throwsType(InvalidStateTransitionException.class, () -> d.transitionTo(DepartureStatus.CANCELLED), "completed is terminal");
    }

    private static void testAvailableSeats() {
        FakeBookingQuery bookings = new FakeBookingQuery();
        TourDeparture d = departure(20, 2);
        bookings.add(booking(d.getId(), BookingStatus.CONFIRMED, 3, money("300"), false));
        bookings.add(booking(d.getId(), BookingStatus.PENDING, 2, money("200"), true));
        InMemoryRepository<TourDeparture> repo = new InMemoryRepository<>(); repo.Add(d);
        DepartureService service = new DepartureService(repo, bookings, AUTH);
        eq(15, service.getAvailableSeats(d.getId()), "available seats subtract active bookings");
        check(service.isOpenForBooking(d.getId()), "future scheduled departure accepts booking");
    }

    private static void testDepartureMinimumUsesConfirmedPassengers() {
        InMemoryRepository<TourDeparture> deps = new InMemoryRepository<>();
        TourDeparture d = departure(20, 5); deps.Add(d);
        FakeBookingQuery bookings = new FakeBookingQuery();
        bookings.add(booking(d.getId(), BookingStatus.PENDING, 5, money("500"), true));
        DepartureService service = new DepartureService(deps, bookings, AUTH);
        check(!service.checkDepartureConditions(d.getId()), "PENDING seat holds do not satisfy minimum confirmed participants");
    }

    private static void testGuideReplacementAfterReadyIsBlocked() {
        InMemoryRepository<TourDeparture> deps = new InMemoryRepository<>();
        TourDeparture d = departure(20, 2); deps.Add(d);
        IDepartureQueryService dq = departureQuery(deps, new FakeBookingQuery());
        InMemoryRepository<TourGuide> guideRepo = new InMemoryRepository<>();
        TourGuide first = guide("Guide Original"), replacement = guide("Guide Replacement");
        guideRepo.Add(first); guideRepo.Add(replacement);
        GuideAssignmentService service = new GuideAssignmentService(new InMemoryRepository<>(),
                new GuideService(guideRepo, AUTH), dq, AUTH);
        GuideAssignment assignment = service.assignGuide(d.getId(), first.getId());
        d.transitionTo(DepartureStatus.PLANNING);
        d.transitionTo(DepartureStatus.READY);
        throwsType(IllegalStateException.class,
                () -> service.replaceGuide(assignment.getId(), replacement.getId(), "replacement"),
                "guide replacement is blocked after departure becomes READY");
        check(assignment.isActive(), "blocked replacement keeps original guide assignment active");
    }

    private static void testDepartureScheduleChangeGuard() {
        InMemoryRepository<TourDeparture> deps = new InMemoryRepository<>();
        TourDeparture d = departure(30, 2); deps.Add(d);
        FakeBookingQuery bookings = new FakeBookingQuery();
        IDepartureQueryService dq = departureQuery(deps, bookings);
        InMemoryRepository<TourGuide> guideRepo = new InMemoryRepository<>();
        TourGuide guide = guide("Schedule Guard"); guideRepo.Add(guide);
        GuideAssignmentService gas = new GuideAssignmentService(new InMemoryRepository<>(), new GuideService(guideRepo, AUTH), dq, AUTH);
        InMemoryRepository<Vehicle> vehicleRepo = new InMemoryRepository<>();
        Vehicle vehicle = new Vehicle("30C-33333", VehicleType.BUS, 30, VehicleStatus.ACTIVE); vehicleRepo.Add(vehicle);
        VehicleAssignmentService vas = new VehicleAssignmentService(new InMemoryRepository<>(), new VehicleService(vehicleRepo, AUTH), dq, bookings, AUTH);
        gas.assignGuide(d.getId(), guide.getId());
        vas.assignVehicle(d.getId(), vehicle.getId());
        DepartureService service = new DepartureService(deps, bookings, AUTH, gas, vas);
        throwsType(IllegalStateException.class, () -> service.updateDeparture(d.getId(), START.plusDays(5), END.plusDays(5), 30),
                "departure dates cannot change while active resource assignments still use the old dates");
        eq(START, d.getStartDate(), "rejected schedule change leaves departure start date unchanged");
    }

    private static void testGuideConflict() {
        InMemoryRepository<TourGuide> guideRepo = new InMemoryRepository<>();
        TourGuide guide = guide("Guide A"); guideRepo.Add(guide);
        GuideService guides = new GuideService(guideRepo, AUTH);
        InMemoryRepository<TourDeparture> deps = new InMemoryRepository<>();
        TourDeparture a = departure(20, 2), b = new TourDeparture("tour-1", START.plusDays(1), END.plusDays(1), 20, 2);
        deps.Add(a); deps.Add(b);
        IDepartureQueryService dq = departureQuery(deps, new FakeBookingQuery());
        InMemoryRepository<GuideAssignment> assignments = new InMemoryRepository<>();
        GuideAssignmentService svc = new GuideAssignmentService(assignments, guides, dq, AUTH);
        svc.assignGuide(a.getId(), guide.getId());
        throwsType(ScheduleConflictException.class, () -> svc.assignGuide(b.getId(), guide.getId()), "overlapping guide assignment rejected");
    }

    private static void testVehicleConflictAndCapacity() {
        InMemoryRepository<Vehicle> vehicleRepo = new InMemoryRepository<>();
        Vehicle bus = new Vehicle("30A-12345", VehicleType.BUS, 40, VehicleStatus.ACTIVE); vehicleRepo.Add(bus);
        VehicleService vehicles = new VehicleService(vehicleRepo, AUTH);
        InMemoryRepository<TourDeparture> deps = new InMemoryRepository<>(); TourDeparture d = departure(50, 2); deps.Add(d);
        FakeBookingQuery bookings = new FakeBookingQuery(); bookings.add(booking(d.getId(), BookingStatus.CONFIRMED, 35, money("3500"), false));
        IDepartureQueryService dq = departureQuery(deps, bookings);
        InMemoryRepository<VehicleAssignment> ar = new InMemoryRepository<>();
        VehicleAssignmentService svc = new VehicleAssignmentService(ar, vehicles, dq, bookings, AUTH);
        svc.assignVehicle(d.getId(), bus.getId()); svc.validateVehicleCapacity(d.getId());
        eq(40, svc.getAssignedCapacity(d.getId()), "assigned capacity uses vehicle seats");
        TourDeparture second = new TourDeparture("tour-1", START.plusDays(1), END.plusDays(1), 40, 2); deps.Add(second);
        throwsType(ScheduleConflictException.class, () -> svc.assignVehicle(second.getId(), bus.getId()), "overlapping vehicle assignment rejected");
    }

    private static void testOperationPlan() {
        InMemoryRepository<OperationPlan> plans = new InMemoryRepository<>();
        FakeBookingQuery bookings = new FakeBookingQuery(); TourDeparture d = departure(60, 2);
        bookings.add(booking(d.getId(), BookingStatus.CONFIRMED, 41, money("4100"), false));
        InMemoryRepository<TourDeparture> deps = new InMemoryRepository<>(); deps.Add(d);
        OperationPlanService service = new OperationPlanService(plans, bookings, departureQuery(deps, bookings), 20, 45, AUTH);
        OperationPlan plan = service.createOperationPlan(d.getId());
        eq(3, service.calculateGuideRequirement(d.getId()), "guide count rounds up per 20 travelers");
        eq(1, service.calculateVehicleRequirement(d.getId()), "estimated vehicle count rounds up by configured seats");
        eq(41, plan.getTotalTravelers(), "plan stores traveler count");
        ResourceRequirement lodging = service.calculateLodgingRequirement(d.getId(), 2, money("2100000"), true);
        ResourceRequirement meals = service.calculateMealRequirement(d.getId(), 3, money("3690000"), true);
        eq(21, lodging.getQuantity(), "lodging requirement calculates room count");
        eq(369, meals.getQuantity(), "meal requirement calculates guest-meal count");
        TourDeparture dayTrip = new TourDeparture("tour-1", START, START, 60, 2); deps.Add(dayTrip);
        bookings.add(booking(dayTrip.getId(), BookingStatus.CONFIRMED, 2, money("200"), false));
        throwsType(IllegalStateException.class, () -> service.calculateLodgingRequirement(dayTrip.getId(), 2, money("100"), true),
                "same-day trip does not create an overnight lodging requirement");
        service.addRequirement(plan.getId(), lodging); service.addRequirement(plan.getId(), meals);
        service.finalizeOperationPlan(plan.getId());
        eq(PlanStatus.FINAL, plan.getStatus(), "plan can be finalized after requirements exist");
    }

    private static void testOperationPlanRefreshRequiresUpdatedServiceNeeds() {
        FakeBookingQuery bookings = new FakeBookingQuery();
        InMemoryRepository<TourDeparture> departures = new InMemoryRepository<>();
        TourDeparture departure = departure(40, 2); departures.Add(departure);
        bookings.add(booking(departure.getId(), BookingStatus.CONFIRMED, 10, money("1000"), false));
        OperationPlanService service = new OperationPlanService(new InMemoryRepository<>(), bookings,
                departureQuery(departures, bookings), 20, 40, AUTH);
        OperationPlan plan = service.createOperationPlan(departure.getId());
        plan.addRequirement(new ResourceRequirement(RequirementType.MEAL, 30, "3 meals per guest", money("300"), true));
        bookings.add(booking(departure.getId(), BookingStatus.CONFIRMED, 5, money("500"), false));
        throwsType(IllegalStateException.class, () -> service.updateOperationPlan(plan.getId()),
                "plan refresh refuses to keep stale manual service quantities after passenger count changes");
        eq(10, plan.getTotalTravelers(), "rejected refresh does not partially change traveler count");
        ResourceRequirement refreshedMeals = new ResourceRequirement(RequirementType.MEAL, 45,
                "3 meals per guest for updated passenger count", money("450"), true);
        service.updateOperationPlan(plan.getId(), List.of(refreshedMeals));
        eq(15, plan.getTotalTravelers(), "explicit refresh updates traveler count");
        eq(45, plan.getRequirements().stream().filter(r -> r.getType() == RequirementType.MEAL)
                .findFirst().orElseThrow().getQuantity(), "explicit refresh replaces stale manual meal quantity");
    }

    private static void testFactoryMethodAndReservationSnapshot() {
        InMemoryRepository<Partner> partners = new InMemoryRepository<>();
        Partner partner = new Partner("Hotel Partner", "Contact", "0900000000", "hotel@example.com", ActiveStatus.ACTIVE); partners.Add(partner);
        InMemoryRepository<LodgingService> lodgingRepo = new InMemoryRepository<>();
        InMemoryRepository<MealService> mealRepo = new InMemoryRepository<>();
        InMemoryRepository<TransportService> transportRepo = new InMemoryRepository<>();
        TourSystem.Data.TravelServiceRepository services = new TourSystem.Data.TravelServiceRepository(lodgingRepo, mealRepo, transportRepo);
        ServiceCatalogService catalog = new ServiceCatalogService(services, new PartnerService(partners, AUTH), AUTH);
        TravelService hotel = catalog.addService(ServiceDto.lodging("Room", partner.getId(), money("100"), "Room cost", true, "Double", 4, 2));
        check(hotel instanceof LodgingService, "factory creates lodging subclass");
        check(partnerServiceContains(partner, hotel.getId()), "catalog links created service to its partner");
        InMemoryRepository<ServiceReservation> reservations = new InMemoryRepository<>(); ServiceReservationService svc = new ServiceReservationService(reservations, catalog, AUTH);
        ServiceReservation r = svc.createServiceReservation("dep-1", hotel.getId(), "req-1", 2, START, END);
        svc.confirmServiceReservation(r.getId());
        catalog.updateService(hotel.getId(), "Room", money("150"), "New price", true);
        eq(money("100"), r.getUnitPriceSnapshot(), "confirmed reservation keeps price snapshot");
        svc.recordServiceCost(r.getId(), CostType.ESTIMATED, money("200"), "estimated");
        svc.recordServiceCost(r.getId(), CostType.ACTUAL, money("230"), "actual");
        svc.recordServiceCost(r.getId(), CostType.ADJUSTMENT, money("10"), "extra");
        svc.recordServiceCost(r.getId(), CostType.REFUND, money("5"), "refund");
        eq(money("235"), r.getTotalCost(), "actual replaces estimated, adjustments add and refunds subtract");
        MealService meal = (MealService) catalog.addService(ServiceDto.meal("Meal", partner.getId(), money("50"), "Meal cost", true, "Lunch", "Set menu"));
        ServiceReservation mealReservation = svc.createServiceReservation("dep-2", meal.getId(), "req-meal", 36, START, END);
        svc.confirmServiceReservation(mealReservation.getId());
        eq(money("1800"), mealReservation.getTotalCost(), "meal quantity represents total servings across the stay and is not multiplied by days twice");
        partner.deactivate(); partners.Update(partner);
        throwsType(IllegalStateException.class, () -> svc.createServiceReservation("dep-1", hotel.getId(), "req", 1, START, END),
                "services from inactive partners cannot be reserved");
    }

    private static void testSameDayLodgingReservationIsRejected() {
        InMemoryRepository<Partner> partners = new InMemoryRepository<>();
        Partner partner = new Partner("Day Trip Hotel", "Contact", "0900000000", "hotel@example.com", ActiveStatus.ACTIVE);
        partners.Add(partner);
        ServiceCatalogService catalog = new ServiceCatalogService(new InMemoryRepository<TravelService>(),
                new PartnerService(partners, AUTH), AUTH);
        LodgingService hotel = (LodgingService) catalog.addService(ServiceDto.lodging(
                "Hotel", partner.getId(), money("100"), "Hotel", true, "Standard", 3, 2));
        ServiceReservationService reservations = new ServiceReservationService(
                new InMemoryRepository<ServiceReservation>(), catalog, AUTH);
        throwsType(IllegalArgumentException.class,
                () -> reservations.createServiceReservation("day-trip", hotel.getId(), "lodging-req", 1, START, START),
                "same-day trip cannot create an overnight lodging reservation");
    }

    private static void testReadinessGate() {
        InMemoryRepository<TourDeparture> deps = new InMemoryRepository<>(); TourDeparture d = departure(30, 10); deps.Add(d);
        FakeBookingQuery bookings = new FakeBookingQuery(); bookings.add(booking(d.getId(), BookingStatus.CONFIRMED, 12, money("1200"), false));
        IDepartureQueryService dq = departureQuery(deps, bookings);
        InMemoryRepository<OperationPlan> planRepo = new InMemoryRepository<>();
        OperationPlan plan = new OperationPlan(d.getId(), 12);
        plan.addRequirement(new ResourceRequirement(RequirementType.GUIDE, 1, "Guide", BigDecimal.ZERO, true));
        plan.addRequirement(new ResourceRequirement(RequirementType.VEHICLE, 1, "Vehicle capacity", BigDecimal.ZERO, true));
        ResourceRequirement mealRequirement = new ResourceRequirement(RequirementType.MEAL, 10, "Meals", money("500"), true);
        plan.addRequirement(mealRequirement);
        plan.finalizePlan(); planRepo.Add(plan);
        InMemoryRepository<TourGuide> gr = new InMemoryRepository<>(); TourGuide guide = guide("Guide Ready"); gr.Add(guide);
        GuideService gs = new GuideService(gr, AUTH); InMemoryRepository<GuideAssignment> gar = new InMemoryRepository<>();
        GuideAssignmentService gas = new GuideAssignmentService(gar, gs, dq, AUTH);
        InMemoryRepository<Vehicle> vr = new InMemoryRepository<>(); Vehicle vehicle = new Vehicle("30B-22222", VehicleType.MINIBUS, 16, VehicleStatus.ACTIVE); vr.Add(vehicle);
        VehicleService vs = new VehicleService(vr, AUTH); InMemoryRepository<VehicleAssignment> var = new InMemoryRepository<>();
        VehicleAssignmentService vas = new VehicleAssignmentService(var, vs, dq, bookings, AUTH);
        InMemoryRepository<Partner> partnerRepo = new InMemoryRepository<>();
        Partner partner = new Partner("Meal Partner", "Contact", "0900000000", "meal@example.com", ActiveStatus.ACTIVE); partnerRepo.Add(partner);
        InMemoryRepository<TravelService> tr = new InMemoryRepository<>(); ServiceCatalogService catalog = new ServiceCatalogService(tr, new PartnerService(partnerRepo, AUTH), AUTH);
        MealService mealService = (MealService) catalog.addService(ServiceDto.meal("Meal", partner.getId(), money("50"), "Meal", true, "Lunch", "Set menu"));
        InMemoryRepository<ServiceReservation> sr = new InMemoryRepository<>(); ServiceReservationService rss = new ServiceReservationService(sr, catalog, AUTH);
        ServiceReservation mealReservation = rss.createServiceReservation(d.getId(), mealService.getId(), mealRequirement.getId(), 10, START.plusDays(1), END);
        ReadinessService readiness = new ReadinessService(dq, bookings, planRepo, gas, vas, rss, AUTH);
        d.transitionTo(DepartureStatus.PLANNING);
        check(!readiness.checkReadiness(d.getId()).isReady(), "readiness fails without guide and vehicle");
        gas.assignGuide(d.getId(), guide.getId()); vas.assignVehicle(d.getId(), vehicle.getId());
        check(!readiness.checkReadiness(d.getId()).isReady(), "readiness still fails while mandatory service is unconfirmed");
        rss.confirmServiceReservation(mealReservation.getId());
        check(!readiness.checkReadiness(d.getId()).isReady(), "mandatory service must cover the full departure period");
        LodgingService wrongTypeService = (LodgingService) catalog.addService(ServiceDto.lodging("Wrong type", partner.getId(), money("100"), "Hotel", true, "Double", 3, 2));
        ServiceReservation wrongTypeReservation = rss.createServiceReservation(d.getId(), wrongTypeService.getId(), mealRequirement.getId(), 10, START, END);
        rss.confirmServiceReservation(wrongTypeReservation.getId());
        check(!readiness.checkReadiness(d.getId()).isReady(), "lodging reservation cannot satisfy a mandatory meal requirement");
        ServiceReservation fullPeriodMeal = rss.createServiceReservation(d.getId(), mealService.getId(), mealRequirement.getId(), 10, START, END);
        rss.confirmServiceReservation(fullPeriodMeal.getId());
        check(readiness.checkReadiness(d.getId()).isReady(), "readiness passes after resources and full-period mandatory service are confirmed");
        DepartureWorkflowService workflow = new DepartureWorkflowService(deps, new DepartureEventPublisher(), readiness, null, AUTH);
        workflow.markDepartureReady(d.getId()); eq(DepartureStatus.READY, d.getStatus(), "workflow moves departure to READY after readiness checks");
    }

    private static void testReadinessUsesConfirmedPassengers() {
        InMemoryRepository<TourDeparture> deps = new InMemoryRepository<>();
        TourDeparture departure = departure(20, 10); deps.Add(departure);
        FakeBookingQuery bookings = new FakeBookingQuery();
        bookings.add(booking(departure.getId(), BookingStatus.CONFIRMED, 9, money("900"), false));
        bookings.add(booking(departure.getId(), BookingStatus.PENDING, 1, money("100"), true));
        IDepartureQueryService departureQuery = departureQuery(deps, bookings);
        InMemoryRepository<OperationPlan> plans = new InMemoryRepository<>();
        InMemoryRepository<TourGuide> guides = new InMemoryRepository<>();
        GuideAssignmentService guideAssignments = new GuideAssignmentService(new InMemoryRepository<>(),
                new GuideService(guides, AUTH), departureQuery, AUTH);
        VehicleAssignmentService vehicleAssignments = new VehicleAssignmentService(new InMemoryRepository<>(),
                new VehicleService(new InMemoryRepository<>(), AUTH), departureQuery, bookings, AUTH);
        ServiceReservationService reservations = new ServiceReservationService(new InMemoryRepository<>(),
                new ServiceCatalogService(new InMemoryRepository<>(), null, AUTH), AUTH);
        ReadinessService readiness = new ReadinessService(departureQuery, bookings, plans, guideAssignments,
                vehicleAssignments, reservations, AUTH);
        check(readiness.checkReadiness(departure.getId()).getIssues().stream()
                .anyMatch(issue -> issue.contains("Chưa đạt số khách tối thiểu")),
                "unconfirmed pending holds do not satisfy the minimum participant requirement");
    }

    private static void testIncidentBlocksCompletion() {
        InMemoryRepository<TourDeparture> deps = new InMemoryRepository<>(); TourDeparture d = departure(20, 2); deps.Add(d);
        FakeBookingQuery bookings = new FakeBookingQuery(); IDepartureQueryService dq = departureQuery(deps, bookings);
        InMemoryRepository<TourGuide> gr = new InMemoryRepository<>(); TourGuide guide = guide("Guide Incident"); gr.Add(guide);
        GuideService gs = new GuideService(gr, AUTH); InMemoryRepository<GuideAssignment> ar = new InMemoryRepository<>();
        GuideAssignmentService gas = new GuideAssignmentService(ar, gs, dq, AUTH); gas.assignGuide(d.getId(), guide.getId());
        InMemoryRepository<TourIncident> ir = new InMemoryRepository<>(); IncidentService incidents = new IncidentService(ir, deps, gas, AUTH);
        d.transitionTo(DepartureStatus.PLANNING); d.transitionTo(DepartureStatus.READY); d.transitionTo(DepartureStatus.IN_PROGRESS);
        TourIncident incident = incidents.reportIncident(d.getId(), guide.getId(), "Vehicle accident", IncidentSeverity.CRITICAL);
        DepartureWorkflowService workflow = new DepartureWorkflowService(deps, new DepartureEventPublisher(), null, incidents, AUTH);
        throwsType(IllegalStateException.class, () -> workflow.completeDeparture(d.getId()), "unresolved critical incident blocks completion");
        incidents.updateIncidentStatus(incident.getId(), IncidentStatus.HANDED_OVER);
        workflow.completeDeparture(d.getId()); eq(DepartureStatus.COMPLETED, d.getStatus(), "handed-over critical incident allows completion");
    }

    private static void testObserverReleasesResources() {
        InMemoryRepository<TourDeparture> deps = new InMemoryRepository<>(); TourDeparture d = departure(20, 2); deps.Add(d);
        FakeBookingQuery bookings = new FakeBookingQuery(); IDepartureQueryService dq = departureQuery(deps, bookings);
        InMemoryRepository<TourGuide> gr = new InMemoryRepository<>(); TourGuide guide = guide("Guide Observer"); gr.Add(guide);
        GuideService gs = new GuideService(gr, AUTH); InMemoryRepository<GuideAssignment> gar = new InMemoryRepository<>();
        GuideAssignmentService gas = new GuideAssignmentService(gar, gs, dq, AUTH); GuideAssignment ga = gas.assignGuide(d.getId(), guide.getId());
        InMemoryRepository<Vehicle> vr = new InMemoryRepository<>(); Vehicle v = new Vehicle("30C-11111", VehicleType.BUS, 30, VehicleStatus.ACTIVE); vr.Add(v);
        VehicleService vs = new VehicleService(vr, AUTH); InMemoryRepository<VehicleAssignment> var = new InMemoryRepository<>();
        VehicleAssignmentService vas = new VehicleAssignmentService(var, vs, dq, bookings, AUTH); VehicleAssignment va = vas.assignVehicle(d.getId(), v.getId());
        InMemoryRepository<TravelService> srvc = new InMemoryRepository<>(); ServiceCatalogService catalog = new ServiceCatalogService(srvc, new PartnerService(new InMemoryRepository<Partner>(), AUTH), AUTH);
        InMemoryRepository<ServiceReservation> rr = new InMemoryRepository<>(); ServiceReservationService rss = new ServiceReservationService(rr, catalog, AUTH);
        ResourceReleaseListener listener = new ResourceReleaseListener(gas, vas, rss); DepartureEventPublisher publisher = new DepartureEventPublisher(); publisher.subscribe(listener);
        d.transitionTo(DepartureStatus.CANCELLED); publisher.notifyCancelled(d.getId(), "not enough guests");
        check(!ga.isActive() && !va.isActive(), "observer releases guide and vehicle assignments on cancellation");
        TourDeparture completed = new TourDeparture("tour-1", START.plusDays(10), END.plusDays(10), 20, 2); deps.Add(completed);
        GuideAssignment completedGuide = gas.assignGuide(completed.getId(), guide.getId());
        VehicleAssignment completedVehicle = vas.assignVehicle(completed.getId(), v.getId());
        publisher.notifyCompleted(completed.getId());
        check(!completedGuide.isActive() && !completedVehicle.isActive(), "observer releases guide and vehicle assignments on completion");
    }

    private static void testObserverRetryAfterFailure() {
        InMemoryRepository<TourDeparture> deps = new InMemoryRepository<>();
        TourDeparture d = departure(20, 2); deps.Add(d);
        int[] calls = {0};
        DepartureEventPublisher publisher = new DepartureEventPublisher();
        publisher.subscribe(new IDepartureEventListener() {
            @Override public void onDepartureCancelled(String id, String reason) {
                calls[0]++;
                if (calls[0] == 1) throw new IllegalStateException("temporary failure");
            }
            @Override public void onDeparturePostponed(String id, LocalDate start, LocalDate end) { }
            @Override public void onDepartureCompleted(String id) { }
        });
        DepartureWorkflowService workflow = new DepartureWorkflowService(deps, publisher, null, null, AUTH);
        throwsType(IllegalStateException.class, () -> workflow.changeDepartureStatus(d.getId(), DepartureStatus.CANCELLED, "test"),
                "failed cancellation listener is reported");
        eq(DepartureStatus.CANCELLED, d.getStatus(), "departure remains cancelled when listener fails");
        workflow.retryDepartureSideEffects(d.getId(), "test");
        eq(2, calls[0], "failed cancellation side effects can be retried");
    }

    private static void testPostponementNotifiesAndReschedules() {
        InMemoryRepository<TourDeparture> deps = new InMemoryRepository<>(); TourDeparture d = departure(30, 2); deps.Add(d);
        FakeBookingQuery bookings = new FakeBookingQuery(); IDepartureQueryService dq = departureQuery(deps, bookings);
        InMemoryRepository<TourGuide> gr = new InMemoryRepository<>(); TourGuide guide = guide("Guide Postpone"); gr.Add(guide);
        GuideService gs = new GuideService(gr, AUTH); InMemoryRepository<GuideAssignment> gar = new InMemoryRepository<>();
        GuideAssignmentService gas = new GuideAssignmentService(gar, gs, dq, AUTH); GuideAssignment assignment = gas.assignGuide(d.getId(), guide.getId());
        InMemoryRepository<Vehicle> vr = new InMemoryRepository<>(); Vehicle vehicle = new Vehicle("30D-44444", VehicleType.BUS, 30, VehicleStatus.ACTIVE); vr.Add(vehicle);
        VehicleService vs = new VehicleService(vr, AUTH); InMemoryRepository<VehicleAssignment> var = new InMemoryRepository<>();
        VehicleAssignmentService vas = new VehicleAssignmentService(var, vs, dq, bookings, AUTH); VehicleAssignment vehicleAssignment = vas.assignVehicle(d.getId(), vehicle.getId());
        ServiceCatalogService catalog = new ServiceCatalogService(new InMemoryRepository<TravelService>(), new PartnerService(new InMemoryRepository<Partner>(), AUTH), AUTH);
        ServiceReservationService reservations = new ServiceReservationService(new InMemoryRepository<ServiceReservation>(), catalog, AUTH);
        DepartureEventPublisher publisher = new DepartureEventPublisher(); publisher.subscribe(new ResourceReleaseListener(gas, vas, reservations));
        d.transitionTo(DepartureStatus.PLANNING);
        LocalDate newStart = START.plusDays(30), newEnd = END.plusDays(30);
        DepartureWorkflowService workflow = new DepartureWorkflowService(deps, publisher, null, null, AUTH);
        workflow.postponeDeparture(d.getId(), newStart, newEnd, "Weather");
        eq(DepartureStatus.SCHEDULED, d.getStatus(), "postponement with new valid dates returns to SCHEDULED");
        eq(newStart, d.getStartDate(), "new departure start date is stored");
        check(!assignment.isActive() && !vehicleAssignment.isActive(), "observer releases guide and vehicle after postponement");
    }

    private static void testProgressAuthorization() {
        InMemoryRepository<TourDeparture> deps = new InMemoryRepository<>(); TourDeparture d = departure(20, 2); deps.Add(d);
        FakeBookingQuery bookings = new FakeBookingQuery(); IDepartureQueryService dq = departureQuery(deps, bookings);
        InMemoryRepository<TourGuide> gr = new InMemoryRepository<>(); TourGuide guide = guide("Assigned Guide"); gr.Add(guide);
        GuideService gs = new GuideService(gr, AUTH); InMemoryRepository<GuideAssignment> ar = new InMemoryRepository<>();
        GuideAssignmentService gas = new GuideAssignmentService(ar, gs, dq, AUTH); gas.assignGuide(d.getId(), guide.getId());
        d.transitionTo(DepartureStatus.PLANNING); d.transitionTo(DepartureStatus.READY); d.transitionTo(DepartureStatus.IN_PROGRESS);
        InMemoryRepository<TourProgressLog> logs = new InMemoryRepository<>(); TourProgressService progress = new TourProgressService(logs, deps, gas, AUTH);
        throwsType(IllegalStateException.class, () -> progress.updateTourProgress(d.getId(), "other-guide", "wrong user"), "unassigned guide cannot update progress");
        TourProgressLog log = progress.updateTourProgress(d.getId(), guide.getId(), "Reached destination");
        eq(DepartureStatus.IN_PROGRESS, log.getStatusSnapshot(), "progress log stores status snapshot");
    }

    private static void testAuthorizationAndObserverResilience() {
        IAuthorizationService denied = new IAuthorizationService() {
            @Override public void ensurePermission(String permissionCode) {
                throw new AuthorizationException("Thiếu quyền " + permissionCode);
            }
            @Override public boolean isCurrentPerson(String personId) { return false; }
        };
        InMemoryRepository<TourDeparture> repo = new InMemoryRepository<>();
        DepartureService departures = new DepartureService(repo, new FakeBookingQuery(), denied);
        throwsType(AuthorizationException.class, () -> departures.createDeparture(departure(20, 2)),
                "departure management is blocked without permission");

        TourProgressService progress = new TourProgressService(new InMemoryRepository<>(), null, null,
                new IAuthorizationService() {
                    @Override public void ensurePermission(String permissionCode) { }
                    @Override public boolean isCurrentPerson(String personId) { return false; }
                });
        throwsType(AuthorizationException.class, () -> progress.updateTourProgress("dep", "another-guide", "note"),
                "guide cannot update progress as another user");

        DepartureEventPublisher publisher = new DepartureEventPublisher();
        boolean[] secondListenerCalled = { false };
        publisher.subscribe(new IDepartureEventListener() {
            @Override public void onDepartureCancelled(String id, String reason) { throw new IllegalStateException("listener failed"); }
            @Override public void onDeparturePostponed(String id, LocalDate start, LocalDate end) { }
            @Override public void onDepartureCompleted(String id) { }
        });
        publisher.subscribe(new IDepartureEventListener() {
            @Override public void onDepartureCancelled(String id, String reason) { secondListenerCalled[0] = true; }
            @Override public void onDeparturePostponed(String id, LocalDate start, LocalDate end) { }
            @Override public void onDepartureCompleted(String id) { }
        });
        throwsType(IllegalStateException.class, () -> publisher.notifyCancelled("dep", "reason"),
                "observer publisher reports aggregated listener failures");
        check(secondListenerCalled[0], "observer publisher still notifies later listeners after a failure");
    }

    private static void testRevenueReport() {
        FakeBookingQuery bookings = new FakeBookingQuery(); TourDeparture d = departure(30, 2);
        Booking confirmed = booking(d.getId(), BookingStatus.CONFIRMED, 2, money("2000"), false);
        bookings.add(confirmed);
        bookings.add(confirmed);
        Booking cancelled = booking(d.getId(), BookingStatus.CANCELLED, 1, money("1000"), false); bookings.add(cancelled);
        InMemoryRepository<TourDeparture> deps = new InMemoryRepository<>(); deps.Add(d);
        FakePaymentQuery payments = new FakePaymentQuery();
        payments.add(payment(bookings.getBookings(null).get(0).getId(), PaymentType.DEPOSIT, money("600"), TransactionStatus.SUCCESS));
        payments.add(payment(cancelled.getId(), PaymentType.REFUND, money("300"), TransactionStatus.SUCCESS));
        payments.add(payment(cancelled.getId(), PaymentType.DEPOSIT, money("100"), TransactionStatus.FAILED));
        RevenueReport report = new RevenueReportService(bookings, payments, departureQuery(deps, bookings), AUTH)
                .generateRevenueReport(new ReportCriteria(null, null, null, null));
        eq(money("2000"), report.getTotalBookingValue(), "only confirmed and completed bookings contribute booking value");
        eq(money("600"), report.getTotalCollected(), "failed payments are excluded");
        eq(money("300"), report.getTotalRefunded(), "successful refunds included even for cancelled bookings");
        eq(money("300"), report.calculateNetCollected(), "net collection subtracts successful refunds");
    }

    private static void testBookingStatistics() {
        FakeBookingQuery bookings = new FakeBookingQuery(); TourDeparture d = departure(30, 2);
        bookings.add(booking(d.getId(), BookingStatus.PENDING, 1, money("100"), true));
        bookings.add(booking(d.getId(), BookingStatus.CONFIRMED, 3, money("300"), false));
        bookings.add(booking(d.getId(), BookingStatus.CANCELLED, 2, money("200"), false));
        BookingStatisticsReport report = new BookingStatisticsService(bookings, AUTH).generateBookingStatistics(new ReportCriteria(null,null,null,null));
        eq(3, report.getTotalBookings(), "active pending holds retained; cancelled bookings retained as their own status");
        eq(6, report.getTotalPassengers(), "passengers counted separately from bookings");
        eq(BigDecimal.valueOf(33.33), report.getRatio(BookingStatus.PENDING), "status ratio uses booking count");
    }

    private static void testProfitReportCostRule() {
        FakeBookingQuery bookings = new FakeBookingQuery(); TourDeparture d = departure(20, 2);
        Booking b = booking(d.getId(), BookingStatus.CONFIRMED, 2, money("2000"), false); bookings.add(b);
        FakePaymentQuery payments = new FakePaymentQuery();
        payments.add(payment(b.getId(), PaymentType.DEPOSIT, money("1000"), TransactionStatus.SUCCESS));
        FakeCostQuery costs = new FakeCostQuery();
        costs.add(new ServiceCostEntry("res-A", CostType.ESTIMATED, money("300"), "est"));
        costs.add(new ServiceCostEntry("res-A", CostType.ACTUAL, money("250"), "actual"));
        costs.add(new ServiceCostEntry("res-A", CostType.ADJUSTMENT, money("20"), "extra"));
        costs.add(new ServiceCostEntry("res-A", CostType.REFUND, money("10"), "refund"));
        costs.add(new ServiceCostEntry("res-B", CostType.ESTIMATED, money("100"), "only estimate"));
        ReportCriteria criteria = new ReportCriteria(null, null, null, d.getId());
        ProfitReport report = new ProfitReportService(costs, payments, bookings, AUTH).generateDepartureProfitReport(criteria);
        eq(money("360"), report.getTotalServiceCost(), "per reservation actual overrides estimate, estimates retained for other reservations");
        eq(money("1000"), report.getNetRevenue(), "profit uses successful payments minus refunds");
        eq(money("640"), report.calculateProfit(), "provisional profit equals net revenue minus service cost");
        eq(money("100"), report.getCostByType().get(CostType.ESTIMATED), "estimated costs are excluded for reservations that have actual costs");
        eq(money("250"), report.getCostByType().get(CostType.ACTUAL), "actual costs are grouped by type");
        eq(money("20"), report.getCostByType().get(CostType.ADJUSTMENT), "adjustments are grouped by type");
        eq(money("10"), report.getCostByType().get(CostType.REFUND), "refunds are grouped by type");
    }


    private static Booking booking(String departureId, BookingStatus status, int passengerCount,
                                   BigDecimal amount, boolean ignoredLegacyHoldFlag) {
        Booking booking = new Booking("CUS-TEST", departureId, 30);
        for (int i = 1; i <= passengerCount; i++) {
            booking.AddPassenger(new BookingPassenger("Passenger " + i,
                    LocalDateTime.of(1990, 1, 1, 0, 0), "ID-" + i, PassengerType.ADULT, null));
        }
        booking.ApplyPricing(amount, 0.3);
        if (status == BookingStatus.CONFIRMED) {
            booking.Confirm();
        } else if (status == BookingStatus.CANCELLED) {
            booking.Cancel("Test cancellation");
        } else if (status == BookingStatus.COMPLETED) {
            booking.Confirm();
            booking.complete();
        } else if (status != BookingStatus.PENDING) {
            throw new IllegalArgumentException("Unsupported test booking status: " + status);
        }
        return booking;
    }

    private static PaymentTransaction payment(String bookingId, PaymentType type, BigDecimal amount,
                                              TransactionStatus status) {
        PaymentTransaction transaction = new PaymentTransaction(bookingId, type, amount, PaymentMethod.BANK_TRANSFER);
        if (status == TransactionStatus.SUCCESS) {
            transaction.MarkSuccess("TEST-" + UUID.randomUUID());
        } else if (status == TransactionStatus.FAILED) {
            transaction.MarkFailed("Simulated failed transaction");
        }
        return transaction;
    }

    private static boolean partnerServiceContains(Partner partner, String serviceId) { return partner.getServiceIds().contains(serviceId); }
    private static TourDeparture departure(int capacity, int minimum) { return new TourDeparture("tour-1", START, END, capacity, minimum); }
    private static TourGuide guide(String name) { return new TourGuide(name, "0900000000", "g@example.com", LocalDateTime.of(1990,1,1,0,0), "LIC-"+name, List.of("Vietnamese"), List.of("Domestic"), GuideStatus.ACTIVE); }
    private static BigDecimal money(String value) { return new BigDecimal(value); }
    private static IDepartureQueryService departureQuery(InMemoryRepository<TourDeparture> repo, IBookingQueryService bookings) {
        return new IDepartureQueryService() {
            public TourDeparture getDeparture(String id) { return repo.GetById(id); }
            public int getAvailableSeats(String id) { TourDeparture d=repo.GetById(id); return Math.max(0,d.getCapacity()-bookings.countBookedSeats(id)); }
            public boolean isOpenForBooking(String id) { TourDeparture d=repo.GetById(id); return d.getStatus()==DepartureStatus.SCHEDULED && d.getStartDate().isAfter(LocalDate.now()) && getAvailableSeats(id)>0; }
        };
    }
    private static void check(boolean value, String message) { if(!value) throw new AssertionError(message); passed++; }
    private static void eq(Object expected, Object actual, String message) { if(!Objects.equals(expected,actual)) throw new AssertionError(message+" expected="+expected+" actual="+actual); passed++; }
    private static void throwsType(Class<? extends Throwable> type, Runnable action, String message) { try { action.run(); } catch(Throwable ex) { if(type.isInstance(ex)){passed++;return;} throw new AssertionError(message+" wrong exception="+ex,ex); } throw new AssertionError(message+" no exception"); }

    private static final class FakeBookingQuery implements IBookingQueryService {
        private final List<Booking> values = new ArrayList<>();
        void add(Booking b) { values.add(b); }
        public List<Booking> getConfirmedBookings(String departureId) { return values.stream().filter(b -> b.getDepartureId().equals(departureId) && b.getStatus()==BookingStatus.CONFIRMED).toList(); }
        public List<BookingPassenger> getPassengerList(String departureId) { return values.stream().filter(b -> b.getDepartureId().equals(departureId) && (b.getStatus()==BookingStatus.CONFIRMED)).flatMap(b->b.getPassengers().stream()).toList(); }
        public int countBookedSeats(String departureId) { return values.stream().filter(b -> b.getDepartureId().equals(departureId) && (b.getStatus()==BookingStatus.CONFIRMED || b.getStatus()==BookingStatus.COMPLETED || (b.getStatus()==BookingStatus.PENDING && b.IsHoldingSeats()))).mapToInt(b -> b.getPassengers().size()).sum(); }
        public List<Booking> getBookings(BookingQueryCriteria criteria) { return new ArrayList<>(values); }
    }
    private static final class FakePaymentQuery implements IPaymentQueryService {
        private final List<PaymentTransaction> values = new ArrayList<>();
        void add(PaymentTransaction tx) { values.add(tx); }
        public BigDecimal getPaidAmount(String bookingId) { return values.stream().filter(t -> t.getBookingId().equals(bookingId) && t.IsSuccess() && t.getType()!=PaymentType.REFUND).map(PaymentTransaction::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add); }
        public List<PaymentTransaction> getTransactions(PaymentQueryCriteria criteria) { return values.stream().filter(t -> criteria.getBookingIds().contains(t.getBookingId())).toList(); }
    }
    private static final class FakeCostQuery implements IServiceCostQueryService {
        private final List<ServiceCostEntry> values = new ArrayList<>();
        void add(ServiceCostEntry entry) { values.add(entry); }
        public List<ServiceCostEntry> getCostEntries(String departureId) { return values; }
    }
}
