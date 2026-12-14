package TourSystem.Presentation;

import TourSystem.Business.ModuleC.AccessLogCriteria;
import TourSystem.Business.ModuleC.AccessLogService;
import TourSystem.Business.ModuleC.AccountDto;
import TourSystem.Business.ModuleC.AccountService;
import TourSystem.Business.ModuleC.AuthorizationService;
import TourSystem.Domain.ModuleC.AccessLog;
import TourSystem.Domain.ModuleC.UserAccount;

import java.util.List;

public class AdminConsole {
    private final ConsoleIO io;
    private final AccountService accountService;
    private final AuthorizationService authorizationService;
    private final AccessLogService accessLogService;
    private final ReportConsole reportConsole;

    public AdminConsole(ConsoleIO io, AccountService accountService,
                        AuthorizationService authorizationService, AccessLogService accessLogService) {
        this(io, accountService, authorizationService, accessLogService, null);
    }

    public AdminConsole(ConsoleIO io, AccountService accountService,
                        AuthorizationService authorizationService, AccessLogService accessLogService,
                        ReportConsole reportConsole) {
        this.io = io;
        this.accountService = accountService;
        this.authorizationService = authorizationService;
        this.accessLogService = accessLogService;
        this.reportConsole = reportConsole;
    }

    public void showMenu() {
        while (true) {
            System.out.println("\n=== MENU QUẢN TRỊ ===");
            System.out.println("1. Quản lý tài khoản");
            System.out.println("2. Gán vai trò");
            System.out.println("3. Xem nhật ký truy cập");
            System.out.println("4. Báo cáo và thống kê");
            System.out.println("0. Đăng xuất");

            switch (io.readInt("Chọn: ")) {
                case 1 -> manageAccounts();
                case 2 -> assignRole();
                case 3 -> viewAccessLogs();
                case 4 -> {
                    if (reportConsole == null) System.out.println("Chưa cấu hình dịch vụ báo cáo.");
                    else reportConsole.showMenu();
                }
                case 0 -> { return; }
                default -> System.out.println("Lựa chọn không hợp lệ.");
            }
        }
    }

    public void manageAccounts() {
        while (true) {
            System.out.println("\n=== QUẢN LÝ TÀI KHOẢN ===");
            System.out.println("1. Tìm / xem tài khoản");
            System.out.println("2. Tạo tài khoản");
            System.out.println("3. Cập nhật tài khoản");
            System.out.println("4. Khóa tài khoản");
            System.out.println("5. Mở khóa tài khoản");
            System.out.println("0. Quay lại");

            switch (io.readInt("Chọn: ")) {
                case 1 -> searchAccounts();
                case 2 -> createAccount();
                case 3 -> updateAccount();
                case 4 -> changeAccountLock(true);
                case 5 -> changeAccountLock(false);
                case 0 -> { return; }
                default -> System.out.println("Lựa chọn không hợp lệ.");
            }
        }
    }

    public void assignRole() {
        try {
            String accountId = io.readLine("Mã tài khoản: ");
            String roleId = io.readLine("Mã vai trò: ");
            authorizationService.AssignRole(accountId, roleId);
            System.out.println("Đã gán vai trò cho tài khoản.");
        } catch (RuntimeException e) {
            showError(e);
        }
    }

    public void viewAccessLogs() {
        try {
            authorizationService.ensurePermission("ACCESS_LOG_VIEW");
            System.out.println("Để trống bộ lọc nếu muốn bỏ qua.");
            String accountId = io.readLine("Mã tài khoản: ");
            String action = io.readLine("Hành động: ");
            String resource = io.readLine("Tài nguyên: ");
            String successInput = io.readLine("Kết quả (y = thành công, n = thất bại, trống = tất cả): ");
            Boolean success = successInput.isBlank() ? null : parseSuccess(successInput);

            List<AccessLog> logs = accessLogService.QueryLogs(
                    new AccessLogCriteria(accountId, action, resource, success, null, null));
            if (logs.isEmpty()) {
                System.out.println("Không tìm thấy nhật ký truy cập.");
                return;
            }
            logs.forEach(log -> System.out.printf("[%s] account=%s | action=%s | resource=%s | %s%n",
                    log.getTimestamp(), log.getAccountId(), log.getAction(), log.getResource(),
                    log.isSuccess() ? "THÀNH CÔNG" : "THẤT BẠI"));
        } catch (RuntimeException e) {
            showError(e);
        }
    }

    private void searchAccounts() {
        try {
            authorizationService.ensurePermission("ACCOUNT_VIEW");
            String keyword = io.readLine("Từ khóa username/email (để trống xem tất cả): ");
            displayAccounts(accountService.searchAccounts(keyword));
        } catch (RuntimeException e) {
            showError(e);
        }
    }

    private void createAccount() {
        try {
            authorizationService.ensurePermission("ACCOUNT_MANAGE");
            authorizationService.ensurePermission("ACCOUNT_ASSIGN_ROLE");
            String username = io.readLine("Username: ");
            String password = io.readLine("Mật khẩu: ");
            String email = io.readLine("Email: ");
            String personId = io.readLine("Mã hồ sơ người dùng (có thể bỏ trống): ");
            String roleId = io.readLine("Mã vai trò: ");
            UserAccount account = accountService.CreateAccount(
                    new AccountDto(personId, username, password, null, roleId, email));
            System.out.printf("Đã tạo tài khoản %s (mã %s).%n", account.getUsername(), account.getId());
        } catch (RuntimeException e) {
            showError(e);
        }
    }

    private void updateAccount() {
        try {
            authorizationService.ensurePermission("ACCOUNT_MANAGE");
            String accountId = io.readLine("Mã tài khoản cần cập nhật: ");
            UserAccount current = findAccount(accountId);
            if (current == null) {
                System.out.println("Không tìm thấy tài khoản.");
                return;
            }

            System.out.printf("Tài khoản %s | email hiện tại: %s | role hiện tại: %s%n",
                    current.getUsername(), current.getEmail(), current.getRoleId());
            String email = io.readLine("Email mới: ");
            String personId = io.readLine("Mã hồ sơ mới (để trống giữ nguyên): ");
            String roleId = io.readLine("Mã vai trò mới (để trống giữ nguyên): ");
            String updatedRoleId = roleId.isBlank() ? current.getRoleId() : roleId;
            if (!updatedRoleId.equals(current.getRoleId())) {
                authorizationService.ensurePermission("ACCOUNT_ASSIGN_ROLE");
            }

            String updatedPersonId = personId.isBlank() ? current.getPersonId() : personId;
            accountService.updateAccount(new AccountDto(updatedPersonId, current.getUsername(), null,
                    current.getId(), updatedRoleId, email));
            System.out.println("Đã cập nhật tài khoản.");
        } catch (RuntimeException e) {
            showError(e);
        }
    }

    private void changeAccountLock(boolean lock) {
        try {
            authorizationService.ensurePermission("ACCOUNT_MANAGE");
            String accountId = io.readLine("Mã tài khoản: ");
            if (lock) {
                accountService.lockAccount(accountId);
                System.out.println("Đã khóa tài khoản.");
            } else {
                accountService.unlockAccount(accountId);
                System.out.println("Đã mở khóa tài khoản.");
            }
        } catch (RuntimeException e) {
            showError(e);
        }
    }

    private UserAccount findAccount(String accountId) {
        return accountService.searchAccounts("").stream()
                .filter(account -> account.getId().equals(accountId))
                .findFirst()
                .orElse(null);
    }

    private static Boolean parseSuccess(String value) {
        if (value.equalsIgnoreCase("y")) return true;
        if (value.equalsIgnoreCase("n")) return false;
        throw new IllegalArgumentException("Nhập y, n hoặc để trống.");
    }

    private static void displayAccounts(List<UserAccount> accounts) {
        if (accounts.isEmpty()) {
            System.out.println("Không tìm thấy tài khoản.");
            return;
        }
        accounts.forEach(account -> System.out.printf("[%s] %s | %s | role=%s | %s%n",
                account.getId(), account.getUsername(), account.getEmail(), account.getRoleId(), account.getStatus()));
    }

    private static void showError(RuntimeException e) {
        System.out.println("Thao tác thất bại: " + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()));
    }
}
