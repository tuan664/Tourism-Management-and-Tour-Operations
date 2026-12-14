package TourSystem.Presentation;

import TourSystem.Business.ModuleB.*;
import TourSystem.Domain.Enums.*;
import TourSystem.Domain.ModuleB.*;
import TourSystem.Domain.ModuleA.BookingPassenger;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Arrays;
import java.util.Locale;

public class OperatorConsole {
    private final ConsoleIO io;
    private final IDepartureService departureService;
    private final OperationPlanService operationPlanService;
    private final GuideService guideService;
    private final GuideAssignmentService guideAssignmentService;
    private final VehicleService vehicleService;
    private final VehicleAssignmentService vehicleAssignmentService;
    private final PartnerService partnerService;
    private final ServiceCatalogService catalogService;
    private final ServiceReservationService reservationService;
    private final IncidentService incidentService;
    private final DepartureWorkflowService workflowService;

    public OperatorConsole(IDepartureService departureService, OperationPlanService operationPlanService,
                           GuideService guideService, GuideAssignmentService guideAssignmentService,
                           VehicleService vehicleService, VehicleAssignmentService vehicleAssignmentService,
                           PartnerService partnerService, ServiceCatalogService catalogService,
                           ServiceReservationService reservationService, IncidentService incidentService,
                           DepartureWorkflowService workflowService) {
        this(departureService, operationPlanService, guideService, guideAssignmentService, vehicleService,
                vehicleAssignmentService, partnerService, catalogService, reservationService, incidentService,
                workflowService, null);
    }

    public OperatorConsole(IDepartureService departureService, OperationPlanService operationPlanService,
                           GuideService guideService, GuideAssignmentService guideAssignmentService,
                           VehicleService vehicleService, VehicleAssignmentService vehicleAssignmentService,
                           PartnerService partnerService, ServiceCatalogService catalogService,
                           ServiceReservationService reservationService, IncidentService incidentService,
                           DepartureWorkflowService workflowService, ConsoleIO io) {
        this.io = io;
        this.departureService = departureService;
        this.operationPlanService = operationPlanService;
        this.guideService = guideService;
        this.guideAssignmentService = guideAssignmentService;
        this.vehicleService = vehicleService;
        this.vehicleAssignmentService = vehicleAssignmentService;
        this.partnerService = partnerService;
        this.catalogService = catalogService;
        this.reservationService = reservationService;
        this.incidentService = incidentService;
        this.workflowService = workflowService;
    }

    public void showMenu() {
        if (io == null) {
            printMenu();
            return;
        }
        while (true) {
            printMenu();
            switch (io.readInt("Chọn: ")) {
                case 1 -> runSafely(this::departureMenu);
                case 2 -> runSafely(this::planningMenu);
                case 3 -> runSafely(this::guideMenu);
                case 4 -> runSafely(this::vehicleMenu);
                case 5 -> runSafely(this::partnerServiceMenu);
                case 6 -> runSafely(this::workflowMenu);
                case 7 -> runSafely(this::incidentMenu);
                case 0 -> { return; }
                default -> System.out.println("Lựa chọn không hợp lệ.");
            }
        }
    }

    private void departureMenu() {
        while (true) {
            System.out.println("\n=== LỊCH KHỞI HÀNH ===");
            System.out.println("1. Tạo chuyến  2. Cập nhật chuyến  3. Xem số chỗ  4. Kiểm tra điều kiện khởi hành  0. Quay lại");
            switch (io.readInt("Chọn: ")) {
                case 1 -> runSafely(() -> {
                    String tourId = io.readLine("Mã tour: ");
                    TourDeparture departure = createDeparture(new TourDeparture(tourId,
                            readDate("Ngày bắt đầu (yyyy-MM-dd): "), readDate("Ngày kết thúc (yyyy-MM-dd): "),
                            io.readInt("Sức chứa: "), io.readInt("Số khách tối thiểu: ")));
                    System.out.printf("Đã tạo chuyến %s.%n", departure.getId());
                });
                case 2 -> runSafely(() -> updateDeparture(io.readLine("Mã chuyến: "),
                        readDate("Ngày bắt đầu mới (yyyy-MM-dd): "),
                        readDate("Ngày kết thúc mới (yyyy-MM-dd): "), io.readInt("Sức chứa mới: ")));
                case 3 -> runSafely(() -> {
                    String id = io.readLine("Mã chuyến: ");
                    System.out.printf("Còn %d chỗ.%n", getAvailableSeats(id));
                });
                case 4 -> runSafely(() -> System.out.println(checkDepartureConditions(
                        io.readLine("Mã chuyến: ")) ? "Đã đủ số khách tối thiểu." : "Chưa đủ số khách tối thiểu."));
                case 0 -> { return; }
                default -> System.out.println("Lựa chọn không hợp lệ.");
            }
        }
    }

    private void planningMenu() {
        while (true) {
            System.out.println("\n=== DANH SÁCH KHÁCH VÀ KẾ HOẠCH ===");
            System.out.println("1. Xem danh sách khách  2. Tạo kế hoạch  3. Cập nhật kế hoạch  4. Thêm nhu cầu  5. Chốt kế hoạch  0. Quay lại");
            switch (io.readInt("Chọn: ")) {
                case 1 -> runSafely(() -> {
                    List<BookingPassenger> passengers = getTravelerManifest(io.readLine("Mã chuyến: "));
                    if (passengers.isEmpty()) System.out.println("Chưa có hành khách.");
                    else passengers.forEach(p -> System.out.printf("%s | %s | %s%n", p.getFullName(), p.getType(), p.getIdentityNo()));
                });
                case 2 -> runSafely(() -> {
                    OperationPlan plan = createOperationPlan(io.readLine("Mã chuyến: "));
                    System.out.printf("Đã tạo kế hoạch %s cho %d khách.%n", plan.getId(), plan.getTotalTravelers());
                });
                case 3 -> runSafely(() -> updateOperationPlan(io.readLine("Mã kế hoạch: ")));
                case 4 -> runSafely(() -> {
                    String planId = io.readLine("Mã kế hoạch: ");
                    RequirementType type = readEnum(RequirementType.class, "Loại nhu cầu (GUIDE/VEHICLE/LODGING/MEAL/OTHER): ");
                    ResourceRequirement requirement = new ResourceRequirement(type, io.readInt("Số lượng: "),
                            io.readLine("Mô tả: "), readMoney("Chi phí dự kiến: "), io.confirm("Bắt buộc?"));
                    addPlanRequirement(planId, requirement);
                    System.out.println("Đã thêm nhu cầu.");
                });
                case 5 -> runSafely(() -> {
                    finalizeOperationPlan(io.readLine("Mã kế hoạch: "));
                    System.out.println("Đã chốt kế hoạch.");
                });
                case 0 -> { return; }
                default -> System.out.println("Lựa chọn không hợp lệ.");
            }
        }
    }

    private void guideMenu() {
        while (true) {
            System.out.println("\n=== HƯỚNG DẪN VIÊN ===");
            System.out.println("1. Tìm  2. Thêm  3. Cập nhật trạng thái  4. Phân công  5. Hủy phân công  6. Xem lịch");
            System.out.println("7. Cập nhật chuyên môn/ngôn ngữ  8. Thay thế hướng dẫn viên  0. Quay lại");
            switch (io.readInt("Chọn: ")) {
                case 1 -> runSafely(() -> {
                    List<TourGuide> guides = searchGuides(io.readLine("Từ khóa: "));
                    guides.forEach(g -> System.out.printf("[%s] %s | %s | %s%n", g.getId(), g.getFullName(), g.getLicenseNo(), g.getStatus()));
                    if (guides.isEmpty()) System.out.println("Không tìm thấy hướng dẫn viên.");
                });
                case 2 -> runSafely(() -> {
                    TourGuide guide = addGuide(new TourGuide(io.readLine("Họ tên: "), io.readLine("Điện thoại: "),
                            io.readLine("Email: "), readDate("Ngày sinh (yyyy-MM-dd): ").atStartOfDay(),
                            io.readLine("Số giấy phép: "), readCsv("Ngôn ngữ (phân cách bằng dấu phẩy): "),
                            readCsv("Chuyên môn (phân cách bằng dấu phẩy): "), GuideStatus.ACTIVE));
                    System.out.printf("Đã thêm hướng dẫn viên %s.%n", guide.getId());
                });
                case 3 -> runSafely(() -> updateGuideStatus(io.readLine("Mã hướng dẫn viên: "),
                        readEnum(GuideStatus.class, "Trạng thái (ACTIVE/ON_LEAVE/INACTIVE): ")));
                case 4 -> runSafely(() -> {
                    GuideAssignment assignment = assignGuide(io.readLine("Mã chuyến: "),
                            io.readLine("Mã hướng dẫn viên: "), io.readLine("Chuyên môn yêu cầu (có thể bỏ trống): "));
                    System.out.printf("Đã tạo phân công %s.%n", assignment.getId());
                });
                case 5 -> runSafely(() -> cancelGuideAssignment(io.readLine("Mã phân công: "), io.readLine("Lý do hủy: ")));
                case 6 -> runSafely(() -> {
                    List<GuideAssignment> schedule = getGuideSchedule(io.readLine("Mã hướng dẫn viên: "));
                    schedule.forEach(a -> System.out.printf("[%s] chuyến=%s | %s - %s | %s%n",
                            a.getId(), a.getDepartureId(), a.getStartDate(), a.getEndDate(), a.getStatus()));
                    if (schedule.isEmpty()) System.out.println("Chưa có lịch phân công.");
                });
                case 7 -> runSafely(() -> updateGuideQualifications(io.readLine("Mã hướng dẫn viên: "),
                        readCsv("Ngôn ngữ mới (phân cách bằng dấu phẩy): "),
                        readCsv("Chuyên môn mới (phân cách bằng dấu phẩy): ")));
                case 8 -> runSafely(() -> {
                    GuideAssignment replacement = replaceGuide(io.readLine("Mã phân công hiện tại: "),
                            io.readLine("Mã hướng dẫn viên thay thế: "), io.readLine("Lý do thay thế: "));
                    System.out.printf("Đã tạo phân công thay thế %s.%n", replacement.getId());
                });
                case 0 -> { return; }
                default -> System.out.println("Lựa chọn không hợp lệ.");
            }
        }
    }

    private void vehicleMenu() {
        while (true) {
            System.out.println("\n=== PHƯƠNG TIỆN ===");
            System.out.println("1. Thêm xe  2. Cập nhật xe  3. Tìm xe  4. Phân công xe  5. Hủy phân công  6. Xem sức chứa đã bố trí  0. Quay lại");
            switch (io.readInt("Chọn: ")) {
                case 1 -> runSafely(() -> {
                    Vehicle vehicle = addVehicle(new Vehicle(io.readLine("Biển số: "),
                            readEnum(VehicleType.class, "Loại xe (BUS/MINIBUS/CAR/OTHER): "),
                            io.readInt("Số ghế: "), VehicleStatus.ACTIVE));
                    System.out.printf("Đã thêm xe %s.%n", vehicle.getId());
                });
                case 2 -> runSafely(() -> updateVehicle(io.readLine("Mã xe: "), io.readInt("Số ghế mới: "),
                        readEnum(VehicleStatus.class, "Trạng thái (ACTIVE/MAINTENANCE/RETIRED): ")));
                case 3 -> runSafely(() -> {
                    List<Vehicle> vehicles = getVehiclesByType(readOptionalEnum(VehicleType.class, "Loại xe (để trống xem tất cả): "));
                    vehicles.forEach(v -> System.out.printf("[%s] %s | %s ghế | %s%n", v.getId(), v.getPlateNo(), v.getPassengerSeats(), v.getStatus()));
                    if (vehicles.isEmpty()) System.out.println("Không tìm thấy xe.");
                });
                case 4 -> runSafely(() -> {
                    VehicleAssignment assignment = assignVehicle(io.readLine("Mã chuyến: "), io.readLine("Mã xe: "));
                    System.out.printf("Đã tạo phân công %s.%n", assignment.getId());
                });
                case 5 -> runSafely(() -> cancelVehicleAssignment(io.readLine("Mã phân công xe: ")));
                case 6 -> runSafely(() -> System.out.printf("Tổng sức chứa xe: %d chỗ.%n",
                        getAssignedVehicleCapacity(io.readLine("Mã chuyến: "))));
                case 0 -> { return; }
                default -> System.out.println("Lựa chọn không hợp lệ.");
            }
        }
    }

    private void partnerServiceMenu() {
        while (true) {
            System.out.println("\n=== ĐỐI TÁC, DỊCH VỤ VÀ CHI PHÍ ===");
            System.out.println("1. Thêm đối tác  2. Tìm đối tác  3. Ngừng hợp tác  4. Tạo dịch vụ  5. Tìm dịch vụ");
            System.out.println("6. Đặt dịch vụ cho chuyến  7. Xác nhận/hủy đặt dịch vụ  8. Ghi chi phí  9. Tính chi phí  0. Quay lại");
            System.out.println("10. Cập nhật đối tác  11. Cập nhật dịch vụ");
            switch (io.readInt("Chọn: ")) {
                case 1 -> runSafely(() -> {
                    Partner partner = addPartner(new Partner(io.readLine("Tên đối tác: "), io.readLine("Người liên hệ: "),
                            io.readLine("Điện thoại: "), io.readLine("Email: "), ActiveStatus.ACTIVE));
                    System.out.printf("Đã thêm đối tác %s.%n", partner.getId());
                });
                case 2 -> runSafely(() -> {
                    List<Partner> partners = searchPartners(io.readLine("Từ khóa: "));
                    partners.forEach(p -> System.out.printf("[%s] %s | %s | %s%n", p.getId(), p.getName(), p.getPhone(), p.getStatus()));
                    if (partners.isEmpty()) System.out.println("Không tìm thấy đối tác.");
                });
                case 3 -> runSafely(() -> deactivatePartner(io.readLine("Mã đối tác: ")));
                case 4 -> runSafely(this::createServiceFromInput);
                case 5 -> runSafely(() -> {
                    List<TravelService> services = searchServices(io.readLine("Từ khóa: "));
                    services.forEach(s -> System.out.printf("[%s] %s | %s VND | partner=%s | khả dụng=%s%n",
                            s.getId(), s.getName(), s.getUnitPrice().toPlainString(), s.getPartnerId(), s.isAvailable()));
                    if (services.isEmpty()) System.out.println("Không tìm thấy dịch vụ.");
                });
                case 6 -> runSafely(() -> {
                    ServiceReservation reservation = reserveService(io.readLine("Mã chuyến: "),
                            io.readLine("Mã dịch vụ: "), io.readLine("Mã nhu cầu (có thể bỏ trống): "),
                            io.readInt("Số lượng: "), readDate("Dùng từ ngày (yyyy-MM-dd): "),
                            readDate("Dùng đến ngày (yyyy-MM-dd): "));
                    System.out.printf("Đã tạo yêu cầu đặt dịch vụ %s.%n", reservation.getId());
                });
                case 7 -> runSafely(() -> {
                    String id = io.readLine("Mã yêu cầu dịch vụ: ");
                    if (io.confirm("Xác nhận yêu cầu?")) confirmReservation(id);
                    else cancelReservation(id);
                    System.out.println("Đã cập nhật yêu cầu dịch vụ.");
                });
                case 8 -> runSafely(() -> recordServiceCost(io.readLine("Mã yêu cầu dịch vụ: "),
                        readEnum(CostType.class, "Loại chi phí (ESTIMATED/ACTUAL/ADJUSTMENT/CANCEL_FEE/REFUND): "),
                        readMoney("Số tiền: "), io.readLine("Ghi chú: ")));
                case 9 -> runSafely(() -> System.out.printf("Tổng chi phí dịch vụ: %s VND.%n",
                        calculateServiceCost(io.readLine("Mã chuyến: ")).toPlainString()));
                case 10 -> runSafely(() -> updatePartner(io.readLine("Mã đối tác: "),
                        io.readLine("Tên: "), io.readLine("Người liên hệ: "),
                        io.readLine("Điện thoại: "), io.readLine("Email: ")));
                case 11 -> runSafely(() -> updateService(io.readLine("Mã dịch vụ: "),
                        io.readLine("Tên dịch vụ: "), readMoney("Đơn giá mới: "),
                        io.readLine("Mô tả: "), io.confirm("Đang cung cấp?")));
                case 0 -> { return; }
                default -> System.out.println("Lựa chọn không hợp lệ.");
            }
        }
    }

    private void createServiceFromInput() {
        ServiceDto.Kind kind = readEnum(ServiceDto.Kind.class, "Loại dịch vụ (LODGING/MEAL/TRANSPORT): ");
        String name = io.readLine("Tên dịch vụ: ");
        String partnerId = io.readLine("Mã đối tác: ");
        BigDecimal unitPrice = readMoney("Đơn giá: ");
        String description = io.readLine("Mô tả: ");
        boolean available = io.confirm("Đang cung cấp?");
        ServiceDto dto = switch (kind) {
            case LODGING -> ServiceDto.lodging(name, partnerId, unitPrice, description, available,
                    io.readLine("Loại phòng: "), io.readInt("Số sao: "), io.readInt("Số khách tối đa/phòng: "));
            case MEAL -> ServiceDto.meal(name, partnerId, unitPrice, description, available,
                    io.readLine("Loại bữa ăn: "), io.readLine("Thực đơn: "));
            case TRANSPORT -> ServiceDto.transport(name, partnerId, unitPrice, description, available,
                    io.readLine("Loại phương tiện: "), io.readLine("Tuyến đường: "), io.readInt("Sức chứa: "));
        };
        TravelService service = addService(dto);
        System.out.printf("Đã thêm dịch vụ %s.%n", service.getId());
    }

    private void workflowMenu() {
        while (true) {
            System.out.println("\n=== TRẠNG THÁI CHUYẾN ===");
            System.out.println("1. Kiểm tra sẵn sàng  2. Đánh dấu READY  3. Bắt đầu chuyến  4. Hoàn thành chuyến");
            System.out.println("5. Hủy chuyến  6. Hoãn chuyến  0. Quay lại");
            switch (io.readInt("Chọn: ")) {
                case 1 -> runSafely(() -> {
                    ReadinessResult result = checkReadiness(io.readLine("Mã chuyến: "));
                    System.out.println(result.summary());
                    result.getIssues().forEach(issue -> System.out.println("- " + issue));
                });
                case 2 -> runSafely(() -> confirmReady(io.readLine("Mã chuyến: ")));
                case 3 -> runSafely(() -> startDeparture(io.readLine("Mã chuyến: ")));
                case 4 -> runSafely(() -> completeDeparture(io.readLine("Mã chuyến: ")));
                case 5 -> runSafely(() -> cancelDeparture(io.readLine("Mã chuyến: "), io.readLine("Lý do hủy: ")));
                case 6 -> runSafely(() -> postponeDeparture(io.readLine("Mã chuyến: "),
                        readDate("Ngày bắt đầu mới (yyyy-MM-dd): "), readDate("Ngày kết thúc mới (yyyy-MM-dd): "),
                        io.readLine("Lý do hoãn: ")));
                case 0 -> { return; }
                default -> System.out.println("Lựa chọn không hợp lệ.");
            }
        }
    }

    private void incidentMenu() {
        while (true) {
            System.out.println("\n=== SỰ CỐ ===");
            System.out.println("1. Xem sự cố của chuyến  2. Cập nhật trạng thái sự cố  0. Quay lại");
            switch (io.readInt("Chọn: ")) {
                case 1 -> runSafely(() -> {
                    List<TourIncident> incidents = getIncidents(io.readLine("Mã chuyến: "));
                    incidents.forEach(i -> System.out.printf("[%s] %s | %s | %s | %s%n",
                            i.getId(), i.getSeverity(), i.getStatus(), i.getReportedAt(), i.getDescription()));
                    if (incidents.isEmpty()) System.out.println("Chuyến này chưa có sự cố.");
                });
                case 2 -> runSafely(() -> updateIncidentStatus(io.readLine("Mã sự cố: "),
                        readEnum(IncidentStatus.class, "Trạng thái (IN_PROGRESS/RESOLVED/HANDED_OVER): ")));
                case 0 -> { return; }
                default -> System.out.println("Lựa chọn không hợp lệ.");
            }
        }
    }

    private LocalDate readDate(String prompt) {
        while (true) {
            String value = io.readLine(prompt);
            try { return LocalDate.parse(value); }
            catch (java.time.format.DateTimeParseException e) { System.out.println("Ngày phải có định dạng yyyy-MM-dd."); }
        }
    }

    private BigDecimal readMoney(String prompt) {
        while (true) {
            try { return new BigDecimal(io.readLine(prompt)); }
            catch (NumberFormatException e) { System.out.println("Nhập một số tiền hợp lệ."); }
        }
    }

    private <E extends Enum<E>> E readEnum(Class<E> enumType, String prompt) {
        while (true) {
            try { return Enum.valueOf(enumType, io.readLine(prompt).trim().toUpperCase(Locale.ROOT)); }
            catch (IllegalArgumentException e) { System.out.println("Giá trị không hợp lệ."); }
        }
    }

    private <E extends Enum<E>> E readOptionalEnum(Class<E> enumType, String prompt) {
        while (true) {
            String value = io.readLine(prompt).trim();
            if (value.isBlank()) return null;
            try { return Enum.valueOf(enumType, value.toUpperCase(Locale.ROOT)); }
            catch (IllegalArgumentException e) { System.out.println("Giá trị không hợp lệ."); }
        }
    }

    private List<String> readCsv(String prompt) {
        return Arrays.stream(io.readLine(prompt).split(","))
                .map(String::trim).filter(value -> !value.isBlank()).toList();
    }

    private void runSafely(Runnable action) {
        try { action.run(); }
        catch (RuntimeException e) {
            System.out.println("Thao tác thất bại: "
                    + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()));
        }
    }

    private static void printMenu() {
        System.out.println("\n=== ĐIỀU HÀNH TOUR ===");
        System.out.println("1. Lịch khởi hành và số chỗ");
        System.out.println("2. Danh sách khách và kế hoạch điều hành");
        System.out.println("3. Hướng dẫn viên và phân công");
        System.out.println("4. Phương tiện");
        System.out.println("5. Đối tác, dịch vụ và chi phí");
        System.out.println("6. Sẵn sàng và trạng thái chuyến");
        System.out.println("7. Sự cố");
        System.out.println("0. Đăng xuất");
    }

    public TourDeparture createDeparture(TourDeparture departure) { return departureService.createDeparture(departure); }
    public void updateDeparture(String id, LocalDate start, LocalDate end, int capacity) { departureService.updateDeparture(id, start, end, capacity); }
    public int getAvailableSeats(String departureId) { return departureService.getAvailableSeats(departureId); }
    public boolean checkDepartureConditions(String departureId) { return departureService.checkDepartureConditions(departureId); }

    public List<BookingPassenger> getTravelerManifest(String departureId) { return operationPlanService.buildTravelerManifest(departureId); }
    public OperationPlan createOperationPlan(String departureId) { return operationPlanService.createOperationPlan(departureId); }
    public void updateOperationPlan(String planId) { operationPlanService.updateOperationPlan(planId); }
    public void addPlanRequirement(String planId, ResourceRequirement requirement) { operationPlanService.addRequirement(planId, requirement); }
    public void finalizeOperationPlan(String planId) { operationPlanService.finalizeOperationPlan(planId); }
    public ResourceRequirement calculateLodgingRequirement(String departureId, int guestsPerRoom, BigDecimal estimatedCost, boolean mandatory) {
        return operationPlanService.calculateLodgingRequirement(departureId, guestsPerRoom, estimatedCost, mandatory);
    }
    public ResourceRequirement calculateMealRequirement(String departureId, int mealsPerPassengerPerDay, BigDecimal estimatedCost, boolean mandatory) {
        return operationPlanService.calculateMealRequirement(departureId, mealsPerPassengerPerDay, estimatedCost, mandatory);
    }

    public TourGuide addGuide(TourGuide guide) { return guideService.addGuide(guide); }
    public void updateGuideStatus(String guideId, GuideStatus status) { guideService.updateGuideStatus(guideId, status); }
    public void updateGuideQualifications(String guideId, List<String> languages, List<String> specialties) {
        guideService.updateQualifications(guideId, languages, specialties);
    }
    public List<TourGuide> searchGuides(String keyword) { return guideService.searchGuides(keyword); }
    public GuideAssignment assignGuide(String departureId, String guideId) { return guideAssignmentService.assignGuide(departureId, guideId); }
    public GuideAssignment assignGuide(String departureId, String guideId, String specialty) {
        return guideAssignmentService.assignGuide(departureId, guideId, specialty);
    }
    public GuideAssignment replaceGuide(String assignmentId, String newGuideId, String reason) {
        return guideAssignmentService.replaceGuide(assignmentId, newGuideId, reason);
    }
    public void cancelGuideAssignment(String assignmentId, String reason) { guideAssignmentService.cancelGuideAssignment(assignmentId, reason); }
    public List<GuideAssignment> getGuideSchedule(String guideId) { return guideAssignmentService.getGuideSchedule(guideId); }

    public Vehicle addVehicle(Vehicle vehicle) { return vehicleService.addVehicle(vehicle); }
    public void updateVehicle(String vehicleId, int seats, VehicleStatus status) { vehicleService.updateVehicle(vehicleId, seats, status); }
    public List<Vehicle> getVehiclesByType(VehicleType type) { return vehicleService.getVehiclesByType(type); }
    public VehicleAssignment assignVehicle(String departureId, String vehicleId) { return vehicleAssignmentService.assignVehicle(departureId, vehicleId); }
    public void cancelVehicleAssignment(String assignmentId) { vehicleAssignmentService.cancelVehicleAssignment(assignmentId); }
    public int getAssignedVehicleCapacity(String departureId) { return vehicleAssignmentService.getAssignedCapacity(departureId); }

    public Partner addPartner(Partner partner) { return partnerService.addPartner(partner); }
    public void updatePartner(String id, String name, String contact, String phone, String email) {
        partnerService.updatePartner(id, name, contact, phone, email);
    }
    public void deactivatePartner(String id) { partnerService.deactivatePartner(id); }
    public List<Partner> searchPartners(String keyword) { return partnerService.searchPartners(keyword); }
    public TravelService addService(ServiceDto dto) { return catalogService.addService(dto); }
    public void updateService(String id, String name, BigDecimal price, String description, boolean available) {
        catalogService.updateService(id, name, price, description, available);
    }
    public List<TravelService> searchServices(String keyword) { return catalogService.searchServices(keyword); }
    public ServiceReservation reserveService(String departureId, String serviceId, String requirementId,
                                             int quantity, LocalDate from, LocalDate to) {
        return reservationService.createServiceReservation(departureId, serviceId, requirementId, quantity, from, to);
    }
    public void confirmReservation(String reservationId) { reservationService.confirmServiceReservation(reservationId); }
    public void cancelReservation(String reservationId) { reservationService.cancelServiceReservation(reservationId); }
    public void recordServiceCost(String reservationId, CostType type, BigDecimal amount, String note) {
        reservationService.recordServiceCost(reservationId, type, amount, note);
    }
    public BigDecimal calculateServiceCost(String departureId) { return reservationService.calculateServiceCost(departureId); }

    public ReadinessResult checkReadiness(String departureId) { return workflowService.checkReadiness(departureId); }
    public void confirmReady(String departureId) { workflowService.markDepartureReady(departureId); }
    public void startDeparture(String departureId) { workflowService.startDeparture(departureId); }
    public void completeDeparture(String departureId) { workflowService.completeDeparture(departureId); }
    public void cancelDeparture(String departureId, String reason) {
        workflowService.changeDepartureStatus(departureId, DepartureStatus.CANCELLED, reason);
    }
    public void postponeDeparture(String departureId, LocalDate newStart, LocalDate newEnd, String reason) {
        workflowService.postponeDeparture(departureId, newStart, newEnd, reason);
    }
    public List<TourIncident> getIncidents(String departureId) { return incidentService.getIncidents(departureId); }
    public void updateIncidentStatus(String incidentId, IncidentStatus status) { incidentService.updateIncidentStatus(incidentId, status); }
}
