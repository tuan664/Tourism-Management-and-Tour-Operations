import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import TourSystem.Business.ModuleC.AccessLogCriteria;
import TourSystem.Business.ModuleC.AccessLogService;
import TourSystem.Business.ModuleC.AccountDto;
import TourSystem.Business.ModuleC.AccountService;
import TourSystem.Business.ModuleC.AuthService;
import TourSystem.Business.ModuleC.AuthorizationService;
import TourSystem.Business.ModuleC.FileNotificationSender;
import TourSystem.Business.ModuleC.OTPGenerator;
import TourSystem.Business.ModuleC.PasswordPolicy;
import TourSystem.Business.ModuleC.PasswordResetService;
import TourSystem.Business.ModuleC.RegisterDto;
import TourSystem.Business.ModuleC.SessionContext;
import TourSystem.Data.AppConfig;
import TourSystem.Data.InMemoryRepository;
import TourSystem.Domain.Enums.AccountStatus;
import TourSystem.Domain.Enums.ActiveStatus;
import TourSystem.Domain.Enums.RoleType;
import TourSystem.Domain.ModuleC.AccessLog;
import TourSystem.Domain.ModuleC.Customer;
import TourSystem.Domain.ModuleC.PasswordResetToken;
import TourSystem.Domain.ModuleC.Permission;
import TourSystem.Domain.ModuleC.Role;
import TourSystem.Domain.ModuleC.UserAccount;
import TourSystem.Exceptions.AuthorizationException;
import TourSystem.Exceptions.BusinessRuleException;
import TourSystem.Exceptions.ValidationException;

/** Verbose, dependency-free service tests for Business.ModuleC. */
public final class ModuleCTests {
    private static int passedCases;
    private static int passedAssertions;
    private static int stepNumber;
    private static final String PASSWORD = "Tour2026!";

    private ModuleCTests() {}

    public static void main(String[] args) throws Exception {
        System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));
        System.out.println("============================================================");
        System.out.println("MODULE C — TEST CHẠY CHI TIẾT");
        System.out.println("Mỗi ca hiển thị dữ liệu chuẩn bị, thao tác và kết quả đối chiếu.");
        System.out.println("============================================================");

        runCase("MC-01", "Chính sách mật khẩu nhận mật khẩu đủ điều kiện và từ chối mật khẩu yếu",
                ModuleCTests::passwordPolicy);
        runCase("MC-02", "Tạo tài khoản, chuẩn hóa tên và từ chối username/email trùng",
                ModuleCTests::createAccountAndRejectDuplicates);
        runCase("MC-03", "Cập nhật email của chính tài khoản và chặn email thuộc tài khoản khác",
                ModuleCTests::updateAccountEmail);
        runCase("MC-04", "Khóa, mở khóa tài khoản và chặn thao tác lặp trạng thái",
                ModuleCTests::lockAndUnlockAccount);
        runCase("MC-05", "Tìm tài khoản theo username/email không phân biệt hoa thường",
                ModuleCTests::searchAccounts);
        runCase("MC-06", "Đăng ký tạo khách hàng, tài khoản CUSTOMER và nhật ký thành công",
                ModuleCTests::registerAccount);
        runCase("MC-07", "Đăng ký username đã tồn tại bị từ chối và được ghi log thất bại",
                ModuleCTests::registerDuplicateUsername);
        runCase("MC-08", "Đăng nhập không phân biệt hoa thường, ghi nhận phiên và thời điểm đăng nhập",
                ModuleCTests::loginSuccess);
        runCase("MC-09", "Sai mật khẩu hoặc username không tồn tại đều bị từ chối và ghi log",
                ModuleCTests::loginFailures);
        runCase("MC-10", "Tài khoản bị khóa không thể đăng nhập",
                ModuleCTests::lockedAccountCannotLogin);
        runCase("MC-11", "Đăng xuất xóa phiên và ghi nhật ký; đăng xuất khi chưa đăng nhập không lỗi",
                ModuleCTests::logout);
        runCase("MC-12", "Đổi mật khẩu kiểm tra mật khẩu cũ và chính sách trước khi cập nhật",
                ModuleCTests::changePassword);
        runCase("MC-13", "Phân quyền kiểm tra quyền, vai trò hiện tại và chủ sở hữu tài khoản",
                ModuleCTests::authorizationChecks);
        runCase("MC-14", "Gán vai trò cần quyền hợp lệ và cập nhật phiên khi đổi vai trò chính mình",
                ModuleCTests::assignRole);
        runCase("MC-15", "Nhật ký truy cập chuẩn hóa tài khoản và lọc/sắp xếp kết quả",
                ModuleCTests::queryAccessLogs);
        runCase("MC-16", "Tiêu chí nhật ký chuẩn hóa bộ lọc và từ chối khoảng ngày không hợp lệ",
                ModuleCTests::accessLogCriteria);
        runCase("MC-17", "OTP có đúng độ dài và chỉ chứa chữ số",
                ModuleCTests::otpFormat);
        runCase("MC-18", "Yêu cầu đặt lại mật khẩu gửi mã và vô hiệu mã yêu cầu cũ",
                ModuleCTests::requestPasswordReset);
        runCase("MC-19", "Username không tồn tại không làm lộ thông tin qua luồng yêu cầu đặt lại",
                ModuleCTests::resetRequestUnknownAccount);
        runCase("MC-20", "Mã sai tăng số lần thử; mã đúng đổi mật khẩu và chỉ dùng được một lần",
                ModuleCTests::confirmPasswordReset);
        runCase("MC-21", "Đạt giới hạn lần nhập sai khiến mã đặt lại không còn sử dụng được",
                ModuleCTests::resetAttemptLimit);
        runCase("MC-22", "Tài khoản khóa không nhận được yêu cầu đặt lại mật khẩu",
                ModuleCTests::lockedAccountResetRequest);
        runCase("MC-23", "Thông báo được ghi ra outbox bằng UTF-8",
                ModuleCTests::fileNotification);

        System.out.println("============================================================");
        System.out.printf("TỔNG KẾT: %d/%d ca test PASS; %d assertion PASS.%n",
                passedCases, 23, passedAssertions);
        System.out.println("============================================================");
    }

    private static void passwordPolicy() {
        PasswordPolicy policy = new PasswordPolicy(8, true);
        step("Cấu hình policy: tối thiểu 8 ký tự, cần có chữ và số.");
        step("Thử mật khẩu hợp lệ [đã ẩn giá trị].");
        checkDoesNotThrow(() -> policy.Validate(PASSWORD), "Mật khẩu đúng policy");
        step("Thử mật khẩu ngắn 'Ab12'.");
        checkThrows(ValidationException.class, () -> policy.Validate("Ab12"), "Mật khẩu dưới 8 ký tự");
        step("Thử mật khẩu chỉ có chữ 'TourismXX'.");
        checkThrows(ValidationException.class, () -> policy.Validate("TourismXX"), "Thiếu chữ số");
        step("Thử mật khẩu chỉ có số '12345678'.");
        checkThrows(ValidationException.class, () -> policy.Validate("12345678"), "Thiếu chữ cái");
    }

    private static void createAccountAndRejectDuplicates() {
        Fixture f = new Fixture();
        AccountService service = new AccountService(f.accounts);
        step("Tạo '  linh  ' với email linh@example.com và vai trò CUSTOMER.");
        UserAccount created = service.CreateAccount(dto("  linh  ", "linh@example.com", "person-1", f.customerRole));
        checkEquals("linh", created.getUsername(), "Username được trim");
        checkEquals(AccountStatus.ACTIVE, created.getStatus(), "Tài khoản mới ở trạng thái ACTIVE");
        checkTrue(created.VerifyPassword(PASSWORD), "Mật khẩu lưu có thể xác minh bằng mật khẩu gốc");
        checkEquals(1, f.accounts.GetAll().size(), "Repository có một tài khoản sau khi tạo");

        step("Tạo username 'LINH' lần nữa, dù email khác.");
        checkThrows(BusinessRuleException.class,
                () -> service.CreateAccount(dto("LINH", "other@example.com", "person-2", f.customerRole)),
                "Username trùng không phân biệt hoa thường");
        step("Tạo username khác nhưng dùng email linh@example.com lần nữa.");
        checkThrows(BusinessRuleException.class,
                () -> service.CreateAccount(dto("other", "LINH@example.com", "person-2", f.customerRole)),
                "Email trùng không phân biệt hoa thường");
        checkEquals(1, f.accounts.GetAll().size(), "Hai yêu cầu trùng không thêm tài khoản");
    }

    private static void updateAccountEmail() {
        Fixture f = new Fixture();
        AccountService service = new AccountService(f.accounts);
        UserAccount first = service.CreateAccount(dto("first", "first@example.com", "p-1", f.customerRole));
        service.CreateAccount(dto("second", "second@example.com", "p-2", f.customerRole));
        step("Cập nhật tài khoản first với email hiện tại của chính nó.");
        UserAccount updated = service.updateAccount(new AccountDto("p-1", "ignored", null,
                first.getId(), f.adminRole.getId(), "first@example.com"));
        checkEquals("first@example.com", updated.getEmail(), "Email hiện tại được chấp nhận");
        checkEquals(f.adminRole.getId(), updated.getRoleId(), "Vai trò được cập nhật");
        step("Cập nhật first bằng email second@example.com đang thuộc tài khoản khác.");
        checkThrows(BusinessRuleException.class,
                () -> service.updateAccount(new AccountDto("p-1", "ignored", null,
                        first.getId(), f.adminRole.getId(), "second@example.com")),
                "Email đang sử dụng bị từ chối");
        checkEquals("first@example.com", f.accounts.GetById(first.getId()).getEmail(),
                "Email không đổi sau yêu cầu cập nhật bị từ chối");
    }

    private static void lockAndUnlockAccount() {
        Fixture f = new Fixture();
        AccountService service = new AccountService(f.accounts);
        UserAccount account = service.CreateAccount(dto("member", "member@example.com", "p-1", f.customerRole));
        step("Khóa tài khoản member.");
        service.lockAccount(account.getId());
        checkEquals(AccountStatus.LOCKED, account.getStatus(), "Trạng thái sau khi khóa");
        step("Thử khóa lần hai tài khoản đã khóa.");
        checkThrows(BusinessRuleException.class, () -> service.lockAccount(account.getId()), "Không khóa lặp");
        step("Mở khóa tài khoản.");
        service.unlockAccount(account.getId());
        checkEquals(AccountStatus.ACTIVE, account.getStatus(), "Trạng thái sau khi mở khóa");
        step("Thử mở khóa lần hai tài khoản đang hoạt động.");
        checkThrows(BusinessRuleException.class, () -> service.unlockAccount(account.getId()), "Không mở khóa lặp");
    }

    private static void searchAccounts() {
        Fixture f = new Fixture();
        AccountService service = new AccountService(f.accounts);
        service.CreateAccount(dto("linh.nguyen", "linh@example.com", "p-1", f.customerRole));
        service.CreateAccount(dto("minh", "minh@sample.org", "p-2", f.customerRole));
        step("Tìm từ khóa 'LINH' để kiểm tra tìm username không phân biệt hoa thường.");
        checkEquals(1, service.searchAccounts("LINH").size(), "Tìm thấy username linh.nguyen");
        step("Tìm từ khóa 'SAMPLE' để kiểm tra tìm một phần email.");
        checkEquals(1, service.searchAccounts("SAMPLE").size(), "Tìm thấy email minh@sample.org");
        step("Tìm với chuỗi chỉ có khoảng trắng; kết quả phải là tất cả tài khoản.");
        checkEquals(2, service.searchAccounts("  ").size(), "Từ khóa rỗng trả về toàn bộ tài khoản");
    }

    private static void registerAccount() {
        Fixture f = new Fixture();
        step("Đăng ký linh với thông tin cá nhân hợp lệ; role CUSTOMER đã được cấu hình.");
        UserAccount account = f.auth.Register(registerDto("linh", "linh@example.com"));
        checkEquals(1, f.accounts.GetAll().size(), "Một tài khoản được tạo");
        checkEquals(1, f.customers.GetAll().size(), "Một hồ sơ khách hàng được tạo");
        Customer customer = f.customers.GetById(account.getPersonId());
        checkEquals("Linh Nguyen", customer.getFullName(), "Hồ sơ gắn đúng với tài khoản");
        checkEquals(f.customerRole.getId(), account.getRoleId(), "Người đăng ký nhận role CUSTOMER");
        checkTrue(f.logs.GetAll().stream().anyMatch(log -> log.getAction().equals("REGISTER")
                && log.isSuccess() && log.getAccountId().equals(account.getId())), "Có log REGISTER thành công");
    }

    private static void registerDuplicateUsername() {
        Fixture f = new Fixture();
        f.auth.Register(registerDto("linh", "linh@example.com"));
        step("Đăng ký lại username 'LINH' với email mới; kiểm tra chặn trùng và trạng thái dữ liệu.");
        checkThrows(BusinessRuleException.class,
                () -> f.auth.Register(registerDto("LINH", "new@example.com")), "Username đã tồn tại");
        checkEquals(1, f.accounts.GetAll().size(), "Không tạo thêm tài khoản");
        checkEquals(1, f.customers.GetAll().size(), "Không tạo hồ sơ khách hàng thừa");
        checkTrue(f.logs.GetAll().stream().anyMatch(log -> log.getAction().equals("REGISTER")
                && !log.isSuccess()), "Có log REGISTER thất bại");
    }

    private static void loginSuccess() {
        Fixture f = new Fixture();
        UserAccount account = f.account("linh", "linh@example.com", "person-1", f.customerRole);
        LocalDateTime beforeLogin = LocalDateTime.now();
        step("Đăng nhập bằng username 'LINH' và mật khẩu đúng [đã ẩn].");
        UserAccount loggedIn = f.auth.Login("LINH", PASSWORD);
        checkEquals(account.getId(), loggedIn.getId(), "Trả về đúng tài khoản");
        checkEquals(account.getId(), f.session.getCurrentAccount().getId(), "Phiên giữ tài khoản vừa đăng nhập");
        checkEquals(f.customerRole.getId(), f.session.getCurrentRole().getId(), "Phiên giữ đúng role");
        checkTrue(!account.getLastLoginAt().isBefore(beforeLogin), "LastLoginAt được cập nhật trong lần đăng nhập");
        checkTrue(f.logs.GetAll().stream().anyMatch(log -> log.getAction().equals("LOGIN") && log.isSuccess()),
                "Có log LOGIN thành công");
    }

    private static void loginFailures() {
        Fixture f = new Fixture();
        UserAccount account = f.account("linh", "linh@example.com", "person-1", f.customerRole);
        step("Đăng nhập tài khoản có thật bằng mật khẩu sai.");
        checkThrows(AuthorizationException.class, () -> f.auth.Login("linh", "Wrong2026!"), "Sai mật khẩu");
        step("Đăng nhập username không tồn tại.");
        checkThrows(AuthorizationException.class, () -> f.auth.Login("missing", PASSWORD), "Không tìm thấy username");
        checkEquals(2L, f.logs.GetAll().stream().filter(log -> log.getAction().equals("LOGIN")
                && !log.isSuccess()).count(), "Hai lần đăng nhập thất bại đều được ghi log");
        checkTrue(f.logs.GetAll().stream().anyMatch(log -> log.getAction().equals("LOGIN")
                && log.getAccountId().equals(account.getId()) && !log.isSuccess()), "Log sai mật khẩu gắn đúng tài khoản");
        checkTrue(f.logs.GetAll().stream().anyMatch(log -> log.getAction().equals("LOGIN")
                && log.getAccountId().equals("UNKNOWN") && !log.isSuccess()), "Log username lạ dùng account UNKNOWN");
        checkEquals(null, f.session.getCurrentAccount(), "Đăng nhập thất bại không tạo phiên");
    }

    private static void lockedAccountCannotLogin() {
        Fixture f = new Fixture();
        UserAccount account = f.account("linh", "linh@example.com", "person-1", f.customerRole);
        account.Lock();
        f.accounts.Update(account);
        step("Đăng nhập bằng thông tin đúng nhưng tài khoản đang LOCKED.");
        checkThrows(AuthorizationException.class, () -> f.auth.Login("linh", PASSWORD), "Tài khoản bị khóa");
        checkTrue(f.logs.GetAll().stream().anyMatch(log -> log.getAccountId().equals(account.getId())
                && log.getAction().equals("LOGIN") && !log.isSuccess()), "Đăng nhập bị khóa được ghi log thất bại");
        checkEquals(null, f.session.getCurrentAccount(), "Không mở phiên cho tài khoản khóa");
    }

    private static void logout() {
        Fixture f = new Fixture();
        UserAccount account = f.account("linh", "linh@example.com", "person-1", f.customerRole);
        f.session.signIn(account, f.customerRole);
        step("Đăng xuất khi phiên hiện tại đang đăng nhập.");
        f.auth.Logout();
        checkEquals(null, f.session.getCurrentAccount(), "Tài khoản phiên đã được xóa");
        checkEquals(null, f.session.getCurrentRole(), "Vai trò phiên đã được xóa");
        checkTrue(f.logs.GetAll().stream().anyMatch(log -> log.getAction().equals("LOGOUT") && log.isSuccess()),
                "Có log LOGOUT thành công");
        step("Gọi đăng xuất lần nữa khi không còn phiên.");
        checkDoesNotThrow(f.auth::Logout, "Đăng xuất khi chưa có phiên");
        checkEquals(1, f.logs.GetAll().size(), "Đăng xuất rỗng không phát sinh log mới");
    }

    private static void changePassword() {
        Fixture f = new Fixture();
        UserAccount account = f.account("linh", "linh@example.com", "person-1", f.customerRole);
        f.session.signIn(account, f.customerRole);
        step("Đổi với mật khẩu cũ sai.");
        checkThrows(AuthorizationException.class,
                () -> f.auth.ChangePassword("wrong", "NewTour2027!"), "Mật khẩu cũ không khớp");
        checkTrue(f.logs.GetAll().stream().anyMatch(log -> log.getAction().equals("CHANGE_PASSWORD")
                && !log.isSuccess()), "Lần đổi thất bại được ghi log");
        step("Đổi với mật khẩu cũ đúng nhưng mật khẩu mới không đủ độ dài.");
        checkThrows(ValidationException.class,
                () -> f.auth.ChangePassword(PASSWORD, "Ab12"), "Mật khẩu mới vi phạm policy");
        step("Đổi bằng mật khẩu cũ đúng và mật khẩu mới hợp lệ [đã ẩn].");
        f.auth.ChangePassword(PASSWORD, "NewTour2027!");
        checkTrue(account.VerifyPassword("NewTour2027!"), "Mật khẩu mới được lưu");
        checkFalse(account.VerifyPassword(PASSWORD), "Mật khẩu cũ không còn hợp lệ");
        checkTrue(f.logs.GetAll().stream().anyMatch(log -> log.getAction().equals("CHANGE_PASSWORD")
                && log.isSuccess()), "Lần đổi thành công được ghi log");
    }

    private static void authorizationChecks() {
        Fixture f = new Fixture();
        Permission view = new Permission("ACCOUNT_VIEW", "Xem tài khoản");
        f.adminRole.GrantPermission(view);
        UserAccount admin = f.account("admin", "admin@example.com", "person-admin", f.adminRole);
        f.session.signIn(admin, f.adminRole);
        AuthorizationService authz = new AuthorizationService(f.accounts, f.roles, f.session);
        step("Kiểm tra quyền ACCOUNT_VIEW khi role hiện tại đã được cấp quyền.");
        checkTrue(authz.HasPermission("account_view"), "Mã quyền so khớp không phân biệt hoa thường");
        checkDoesNotThrow(() -> authz.EnsurePermission("ACCOUNT_VIEW"), "EnsurePermission với quyền đã cấp");
        checkFalse(authz.HasPermission(""), "Mã quyền rỗng luôn bị từ chối");
        checkTrue(authz.isCurrentPerson("person-admin"), "Nhận diện đúng personId của phiên");
        checkFalse(authz.isCurrentPerson("another-person"), "Từ chối personId khác");
        f.session.signIn(admin, f.customerRole);
        step("Đổi role phiên sang CUSTOMER, rồi yêu cầu quyền ACCOUNT_VIEW.");
        checkThrows(AuthorizationException.class, () -> authz.EnsurePermission("ACCOUNT_VIEW"),
                "Role không có quyền bị từ chối");
        checkFalse(authz.isCurrentPerson(null), "personId null không được xem là chủ phiên");
    }

    private static void assignRole() {
        Fixture f = new Fixture();
        f.adminRole.GrantPermission(new Permission("ACCOUNT_ASSIGN_ROLE", "Gán vai trò"));
        UserAccount admin = f.account("admin", "admin@example.com", "person-admin", f.adminRole);
        f.session.signIn(admin, f.adminRole);
        AuthorizationService authz = new AuthorizationService(f.accounts, f.roles, f.session);
        step("Admin đang đăng nhập tự đổi role sang OPERATOR; quyền gán role đã được cấp.");
        authz.AssignRole(admin.getId(), f.operatorRole.getId());
        checkEquals(f.operatorRole.getId(), f.accounts.GetById(admin.getId()).getRoleId(),
                "Role mới được lưu vào repository");
        checkEquals(f.operatorRole.getId(), f.session.getCurrentRole().getId(),
                "Role mới được áp dụng ngay trong phiên hiện tại");

        UserAccount member = f.account("member", "member@example.com", "person-member", f.customerRole);
        f.session.signIn(member, f.customerRole);
        step("Member không có quyền thử gán role OPERATOR.");
        checkThrows(AuthorizationException.class, () -> authz.AssignRole(member.getId(), f.operatorRole.getId()),
                "Không đủ quyền để gán role");
        checkEquals(f.customerRole.getId(), member.getRoleId(), "Role không đổi sau yêu cầu bị từ chối");
    }

    private static void queryAccessLogs() {
        Fixture f = new Fixture();
        LocalDateTime t10 = LocalDateTime.of(2026, 1, 1, 10, 0);
        LocalDateTime t11 = t10.plusHours(1);
        LocalDateTime t12 = t10.plusHours(2);
        f.logs.Add(new AccessLog("acct-1", "LOGIN", "Authentication", true, t10));
        f.logs.Add(new AccessLog("acct-2", "LOGOUT", "Authentication", true, t11));
        f.logs.Add(new AccessLog("acct-1", "LOGIN", "Authentication", false, t12));
        step("Truy vấn không bộ lọc; dữ liệu mẫu có timestamp 10:00, 11:00, 12:00.");
        List<AccessLog> all = f.logService.QueryLogs(null);
        checkEquals(3, all.size(), "Trả về đủ ba log");
        checkEquals(t12, all.get(0).getTimestamp(), "Log mới nhất đứng đầu");
        step("Lọc acct-1, action chứa 'log', resource chứa 'AUTH', success=true, từ 10:00 đến 12:00.");
        AccessLogCriteria criteria = new AccessLogCriteria(" acct-1 ", "log", "AUTH", true, t10, t12);
        List<AccessLog> filtered = f.logService.QueryLogs(criteria);
        checkEquals(1, filtered.size(), "Chỉ log thành công khớp toàn bộ bộ lọc");
        checkEquals(t10, filtered.get(0).getTimestamp(), "Log đúng là bản ghi 10:00");
        step("Ghi log với accountId trống để kiểm tra giá trị dự phòng UNKNOWN.");
        AccessLog written = f.logService.LogAccess("  ", "LOGIN", "authentication", false);
        checkEquals("UNKNOWN", written.getAccountId(), "accountId rỗng được chuẩn hóa");
        checkEquals(4, f.logs.GetAll().size(), "Log mới được lưu vào repository");
    }

    private static void accessLogCriteria() {
        LocalDateTime from = LocalDateTime.of(2026, 2, 1, 0, 0);
        LocalDateTime to = from.plusDays(1);
        step("Tạo criteria với chuỗi có khoảng trắng thừa.");
        AccessLogCriteria criteria = new AccessLogCriteria(" acct ", " LOGIN ", " auth ", null, from, to);
        checkEquals("acct", criteria.getAccountId(), "Account ID được trim");
        checkEquals("LOGIN", criteria.getAction(), "Action được trim");
        checkEquals("auth", criteria.getResource(), "Resource được trim");
        step("Tạo criteria có ngày kết thúc trước ngày bắt đầu.");
        checkThrows(ValidationException.class,
                () -> new AccessLogCriteria(null, null, null, null, to, from), "Khoảng thời gian đảo ngược");
        step("Tạo criteria với chuỗi lọc chỉ có khoảng trắng.");
        AccessLogCriteria blank = new AccessLogCriteria("  ", "", null, null, null, null);
        checkEquals(null, blank.getAccountId(), "Bộ lọc trắng được coi như không đặt");
        checkEquals(null, blank.getAction(), "Action trắng được coi như không đặt");
    }

    private static void otpFormat() {
        OTPGenerator generator = new OTPGenerator(6);
        step("Sinh một mã OTP với cấu hình độ dài 6.");
        String code = generator.generate();
        checkEquals(6, code.length(), "OTP có đúng 6 ký tự");
        checkTrue(code.matches("\\d{6}"), "OTP chỉ gồm chữ số, cho phép số 0 ở đầu");
    }

    private static void requestPasswordReset() {
        Fixture f = new Fixture();
        UserAccount account = f.account("linh", "linh@example.com", "person-1", f.customerRole);
        CapturingSender sender = new CapturingSender();
        PasswordResetService reset = f.resetService(sender);
        step("Gửi yêu cầu lần đầu cho 'LINH'; username được tìm không phân biệt hoa thường.");
        reset.RequestPasswordReset("LINH");
        PasswordResetToken firstToken = f.tokens.GetAll().get(0);
        String firstCode = extractOtp(sender.message);
        checkEquals("linh@example.com", sender.recipient, "Thông báo gửi tới email tài khoản");
        checkTrue(firstToken.VerifyCode(firstCode), "OTP trong thông báo khớp token đã lưu dạng hash");
        checkTrue(f.logs.GetAll().stream().anyMatch(log -> log.getAction().equals("PASSWORD_RESET_REQUEST")
                && log.isSuccess()), "Có log yêu cầu đặt lại thành công");
        step("Gửi yêu cầu thứ hai cho cùng tài khoản; mã cũ phải mất hiệu lực.");
        reset.RequestPasswordReset("linh");
        checkEquals(2, f.tokens.GetAll().size(), "Mỗi yêu cầu tạo một token");
        checkTrue(firstToken.IsUsed(), "Token cũ đã được đánh dấu đã dùng");
        PasswordResetToken latest = f.tokens.GetAll().stream().filter(token -> !token.IsUsed()).findFirst().orElseThrow();
        checkTrue(latest.VerifyCode(extractOtp(sender.message)), "Thông báo mới mang mã của token mới");
        checkEquals(account.getId(), latest.getAccountId(), "Token thuộc đúng tài khoản");
    }

    private static void resetRequestUnknownAccount() {
        Fixture f = new Fixture();
        CapturingSender sender = new CapturingSender();
        PasswordResetService reset = f.resetService(sender);
        step("Yêu cầu đặt lại username không tồn tại.");
        checkDoesNotThrow(() -> reset.RequestPasswordReset("missing"), "Phản hồi chung, không ném lỗi");
        checkEquals(0, f.tokens.GetAll().size(), "Không tạo token cho username không tồn tại");
        checkEquals(null, sender.recipient, "Không gửi thông báo");
        checkEquals(0, f.logs.GetAll().size(), "Không tạo log gắn với tài khoản không tồn tại");
    }

    private static void confirmPasswordReset() {
        Fixture f = new Fixture();
        UserAccount account = f.account("linh", "linh@example.com", "person-1", f.customerRole);
        CapturingSender sender = new CapturingSender();
        PasswordResetService reset = f.resetService(sender);
        reset.RequestPasswordReset("linh");
        PasswordResetToken token = f.tokens.GetAll().get(0);
        String code = extractOtp(sender.message);
        String wrongCode = code.equals("000000") ? "000001" : "000000";
        step("Xác nhận bằng mã sai có cùng định dạng 6 chữ số.");
        checkThrows(BusinessRuleException.class,
                () -> reset.ConfirmPasswordReset("linh", wrongCode, "Reset2027!"), "Mã không khớp");
        checkEquals(1, token.getFailedAttempts(), "Số lần nhập sai tăng lên 1 và được lưu");
        checkFalse(token.IsUsed(), "Mã còn hoạt động trước khi hết số lần thử");
        step("Xác nhận bằng OTP đúng và mật khẩu mới hợp lệ [đã ẩn].");
        reset.ConfirmPasswordReset("LINH", code, "Reset2027!");
        checkTrue(account.VerifyPassword("Reset2027!"), "Mật khẩu mới được cập nhật");
        checkTrue(token.IsUsed(), "Token được đánh dấu đã sử dụng");
        checkTrue(f.logs.GetAll().stream().anyMatch(log -> log.getAction().equals("PASSWORD_RESET_CONFIRM")
                && log.isSuccess()), "Có log xác nhận thành công");
        step("Thử dùng lại cùng OTP sau khi hoàn tất.");
        checkThrows(BusinessRuleException.class,
                () -> reset.ConfirmPasswordReset("linh", code, "Another2027!"), "OTP chỉ dùng một lần");
        checkTrue(account.VerifyPassword("Reset2027!"), "Mật khẩu không đổi khi dùng lại OTP");
    }

    private static void resetAttemptLimit() {
        Fixture f = new Fixture();
        UserAccount account = f.account("linh", "linh@example.com", "person-1", f.customerRole);
        CapturingSender sender = new CapturingSender();
        PasswordResetService reset = f.resetService(sender);
        reset.RequestPasswordReset("linh");
        PasswordResetToken token = f.tokens.GetAll().get(0);
        String code = extractOtp(sender.message);
        String wrongCode = code.equals("000000") ? "000001" : "000000";
        step("Nhập sai OTP đúng 5 lần (giới hạn cấu hình mặc định là 5).");
        for (int i = 0; i < 5; i++) {
            final int attempt = i + 1;
            checkThrows(BusinessRuleException.class,
                    () -> reset.ConfirmPasswordReset("linh", wrongCode, "Reset2027!"),
                    "Lần nhập sai thứ " + attempt);
        }
        checkEquals(5, token.getFailedAttempts(), "Token ghi nhận đủ 5 lần thất bại");
        step("Nhập OTP đúng sau khi đã hết lượt.");
        checkThrows(BusinessRuleException.class,
                () -> reset.ConfirmPasswordReset("linh", code, "Reset2027!"), "Hết số lần thử");
        checkFalse(account.VerifyPassword("Reset2027!"), "Mật khẩu không đổi khi token hết lượt thử");
    }

    private static void lockedAccountResetRequest() {
        Fixture f = new Fixture();
        UserAccount account = f.account("locked", "locked@example.com", "person-1", f.customerRole);
        account.Lock();
        f.accounts.Update(account);
        CapturingSender sender = new CapturingSender();
        PasswordResetService reset = f.resetService(sender);
        step("Yêu cầu đặt lại cho tài khoản LOCKED.");
        reset.RequestPasswordReset("locked");
        checkEquals(0, f.tokens.GetAll().size(), "Không tạo mã đặt lại cho tài khoản khóa");
        checkEquals(null, sender.recipient, "Không gửi mã tới email tài khoản khóa");
        checkTrue(f.logs.GetAll().stream().anyMatch(log -> log.getAction().equals("PASSWORD_RESET_REQUEST")
                && !log.isSuccess()), "Yêu cầu bị từ chối được ghi log thất bại");
    }

    private static void fileNotification() throws IOException {
        Path outbox = Files.createTempDirectory("module-c-outbox-");
        try {
            FileNotificationSender sender = new FileNotificationSender(outbox.toString());
            step("Gửi thông báo có nội dung tiếng Việt; kiểm tra file UTF-8 trong thư mục tạm.");
            sender.Send("user@example.com", "Đặt lại mật khẩu", "Mã xác nhận: 123456");
            List<Path> files;
            try (Stream<Path> paths = Files.list(outbox)) {
                files = paths.toList();
            }
            checkEquals(1, files.size(), "Outbox có đúng một file thông báo");
            String content = Files.readString(files.get(0), StandardCharsets.UTF_8);
            checkTrue(content.contains("To: user@example.com"), "File chứa người nhận");
            checkTrue(content.contains("Subject: Đặt lại mật khẩu"), "File giữ nguyên tiếng Việt UTF-8");
            checkTrue(content.contains("Mã xác nhận: 123456"), "File chứa nội dung thông báo");
            step("Thử gửi với người nhận rỗng.");
            checkThrows(IllegalArgumentException.class,
                    () -> sender.Send(" ", "Subject", "Body"), "Người nhận không được rỗng");
        } finally {
            try (Stream<Path> paths = Files.walk(outbox)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
            }
        }
    }

    private static AccountDto dto(String username, String email, String personId, Role role) {
        return new AccountDto(personId, username, PASSWORD, null, role.getId(), email);
    }

    private static RegisterDto registerDto(String username, String email) {
        return new RegisterDto(username, PASSWORD, email, "Linh Nguyen", "0900000000",
                LocalDateTime.of(1995, 4, 12, 0, 0), "Hanoi", "ID-001");
    }

    private static String extractOtp(String message) {
        Matcher matcher = Pattern.compile("\\b\\d{6}\\b").matcher(message);
        if (!matcher.find()) throw new AssertionError("Không tìm được OTP 6 chữ số trong nội dung gửi: " + message);
        return matcher.group();
    }

    private static void runCase(String id, String name, ThrowingRunnable body) throws Exception {
        stepNumber = 0;
        System.out.printf("%n[%s] %s%n", id, name);
        try {
            body.run();
            passedCases++;
            System.out.printf("[%s] KẾT QUẢ: PASS%n", id);
        } catch (Throwable failure) {
            System.out.printf("[%s] KẾT QUẢ: FAIL — %s: %s%n", id,
                    failure.getClass().getSimpleName(), failure.getMessage());
            throw new AssertionError("Test case " + id + " thất bại: " + name, failure);
        }
    }

    private static void step(String description) {
        System.out.printf("   Bước %d: %s%n", ++stepNumber, description);
    }

    private static void checkEquals(Object expected, Object actual, String description) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            System.out.printf("      [FAIL] %s | mong đợi: %s | thực tế: %s%n",
                    description, expected, actual);
            throw new AssertionError(description + " (expected=" + expected + ", actual=" + actual + ")");
        }
        passedAssertions++;
        System.out.printf("      [PASS] %s | mong đợi: %s | thực tế: %s%n", description, expected, actual);
    }

    private static void checkTrue(boolean actual, String description) {
        checkEquals(true, actual, description);
    }

    private static void checkFalse(boolean actual, String description) {
        checkEquals(false, actual, description);
    }

    private static void checkThrows(Class<? extends Throwable> expectedType, ThrowingRunnable action,
                                    String description) {
        try {
            action.run();
        } catch (Throwable actual) {
            if (expectedType.isInstance(actual)) {
                passedAssertions++;
                System.out.printf("      [PASS] %s | mong đợi exception: %s | thực tế: %s%n",
                        description, expectedType.getSimpleName(), actual.getClass().getSimpleName());
                return;
            }
            System.out.printf("      [FAIL] %s | mong đợi exception: %s | thực tế: %s%n",
                    description, expectedType.getSimpleName(), actual.getClass().getSimpleName());
            throw new AssertionError(description + " (expected " + expectedType.getSimpleName()
                    + ", actual " + actual.getClass().getSimpleName() + ")", actual);
        }
        System.out.printf("      [FAIL] %s | mong đợi exception: %s | thực tế: không có exception%n",
                description, expectedType.getSimpleName());
        throw new AssertionError(description + " (expected " + expectedType.getSimpleName() + ")");
    }

    private static void checkDoesNotThrow(ThrowingRunnable action, String description) {
        try {
            action.run();
            passedAssertions++;
            System.out.printf("      [PASS] %s | mong đợi: không có exception | thực tế: không có exception%n",
                    description);
        } catch (Throwable actual) {
            System.out.printf("      [FAIL] %s | mong đợi: không có exception | thực tế: %s%n",
                    description, actual.getClass().getSimpleName());
            throw new AssertionError(description + " (unexpected " + actual.getClass().getSimpleName() + ")", actual);
        }
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }

    private static final class Fixture {
        final InMemoryRepository<UserAccount> accounts = new InMemoryRepository<>();
        final InMemoryRepository<Customer> customers = new InMemoryRepository<>();
        final InMemoryRepository<Role> roles = new InMemoryRepository<>();
        final InMemoryRepository<AccessLog> logs = new InMemoryRepository<>();
        final InMemoryRepository<PasswordResetToken> tokens = new InMemoryRepository<>();
        final Role customerRole = new Role(RoleType.CUSTOMER);
        final Role adminRole = new Role(RoleType.ADMIN);
        final Role operatorRole = new Role(RoleType.OPERATOR);
        final SessionContext session = SessionContext.getInstance();
        final AccessLogService logService = new AccessLogService(logs);
        final PasswordPolicy policy = new PasswordPolicy(8, true);
        final AuthService auth;

        Fixture() {
            session.signOut();
            roles.Add(customerRole);
            roles.Add(adminRole);
            roles.Add(operatorRole);
            auth = new AuthService(accounts, customers, roles, logService, policy, session);
        }

        UserAccount account(String username, String email, String personId, Role role) {
            UserAccount created = new UserAccount(username, PASSWORD, email, personId, role.getId());
            accounts.Add(created);
            return created;
        }

        PasswordResetService resetService(CapturingSender sender) {
            return new PasswordResetService(accounts, tokens, sender, new OTPGenerator(6), policy,
                    logService, new AppConfig());
        }
    }

    private static final class CapturingSender implements TourSystem.Business.ModuleC.INotificationSender {
        String recipient;
        String subject;
        String message;

        @Override
        public void Send(String recipient, String subject, String message) {
            this.recipient = recipient;
            this.subject = subject;
            this.message = message;
        }
    }
}
