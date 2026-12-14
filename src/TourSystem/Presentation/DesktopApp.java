package TourSystem.Presentation;

import TourSystem.Business.ModuleB.ReadinessResult;
import TourSystem.Business.ModuleC.RegisterDto;
import TourSystem.Business.ModuleC.PasswordPolicy;
import TourSystem.Business.ModuleC.SessionContext;
import TourSystem.Domain.Enums.*;
import TourSystem.Domain.ModuleA.*;
import TourSystem.Domain.ModuleB.*;
import TourSystem.Domain.ModuleC.AccessLog;
import TourSystem.Domain.ModuleC.Role;
import TourSystem.Domain.ModuleC.UserAccount;
import TourSystem.Domain.ModuleD.*;
import TourSystem.Exceptions.AuthorizationException;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Desktop presentation for the existing tour management services. */
public final class DesktopApp {
    private static final Color NAVY = new Color(19, 39, 62);
    private static final Color BLUE = new Color(31, 111, 235);
    private static final Color CANVAS = new Color(244, 247, 251);
    private static final Color INK = new Color(30, 43, 58);
    private static final Color MUTED = new Color(110, 124, 142);
    private final ServiceContainer services;
    private final JFrame frame = new JFrame("Hành Trình | Quản lý tour");
    private final JPanel root = new JPanel(new BorderLayout());
    private final JPanel pageHost = new JPanel(new BorderLayout());
    private UserAccount account;
    private Role role;
    private String currentPage = "home";
    private List<Tour> tourRows = List.of();
    private List<Booking> bookingRows = List.of();
    private List<UserAccount> accountRows = List.of();
    private List<TourDeparture> departureRows = List.of();
    private List<AccessLog> logRows = List.of();
    private List<TourProgressLog> progressRows = List.of();
    private List<TourIncident> incidentRows = List.of();

    private DesktopApp() {
        services = new ServiceContainer();
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setMinimumSize(new Dimension(1000, 680));
        frame.setSize(1280, 820);
        frame.setLocationRelativeTo(null);
        frame.setContentPane(root);
    }

    public static void launch() {
        SwingUtilities.invokeLater(() -> new DesktopApp().showLogin());
    }

    private void showLogin() {
        if (needsInitialAdmin()) {
            showInitialAdminSetup();
            return;
        }
        root.removeAll();
        root.setBackground(CANVAS);
        JPanel backdrop = new JPanel(new GridBagLayout());
        backdrop.setBackground(CANVAS);
        JPanel card = new JPanel(new BorderLayout(0, 22));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(226, 233, 241)), new EmptyBorder(34, 38, 34, 38)));
        card.setPreferredSize(new Dimension(470, 535));

        JPanel brand = new JPanel(new BorderLayout(0, 8));
        brand.setOpaque(false);
        JLabel mark = new JLabel("HÀNH TRÌNH", SwingConstants.CENTER);
        mark.setFont(new Font("SansSerif", Font.BOLD, 13));
        mark.setForeground(BLUE);
        JLabel title = new JLabel("Chào mừng trở lại", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 27));
        title.setForeground(INK);
        JLabel caption = new JLabel("Đăng nhập để tiếp tục quản lý chuyến đi của bạn.", SwingConstants.CENTER);
        caption.setForeground(MUTED);
        brand.add(mark, BorderLayout.NORTH);
        JPanel headings = new JPanel(new GridLayout(2, 1, 0, 6));
        headings.setOpaque(false);
        headings.add(title);
        headings.add(caption);
        brand.add(headings, BorderLayout.CENTER);

        JTextField username = field();
        JPasswordField password = new JPasswordField();
        styleField(password);
        JPanel form = new JPanel(new GridLayout(4, 1, 0, 7));
        form.setOpaque(false);
        form.add(labelled("Tên đăng nhập", username));
        form.add(labelled("Mật khẩu", password));
        JButton signIn = primaryButton("Đăng nhập");
        form.add(signIn);
        JPanel links = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        links.setOpaque(false);
        JButton register = linkButton("Tạo tài khoản khách hàng");
        JButton forgot = linkButton("Quên mật khẩu?");
        links.add(register);
        links.add(forgot);

        signIn.addActionListener(e -> login(username.getText(), new String(password.getPassword())));
        password.addActionListener(e -> login(username.getText(), new String(password.getPassword())));
        register.addActionListener(e -> register());
        forgot.addActionListener(e -> resetPassword());
        card.add(brand, BorderLayout.NORTH);
        card.add(form, BorderLayout.CENTER);
        card.add(links, BorderLayout.SOUTH);
        backdrop.add(card);
        root.add(backdrop, BorderLayout.CENTER);
        root.revalidate();
        root.repaint();
        frame.setVisible(true);
    }

    private boolean needsInitialAdmin() {
        String adminRoleId = services.getRole(RoleType.ADMIN).getId();
        return services.accounts().searchAccounts("").stream().noneMatch(a -> adminRoleId.equals(a.getRoleId()) && !a.isLocked());
    }

    private void showInitialAdminSetup() {
        root.removeAll();
        root.setBackground(CANVAS);
        JPanel backdrop = new JPanel(new GridBagLayout()); backdrop.setBackground(CANVAS);
        JPanel card = new JPanel(new BorderLayout(0, 22));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(226, 233, 241)),
                new EmptyBorder(34, 38, 34, 38)));
        card.setPreferredSize(new Dimension(500, 430));
        JPanel heading = new JPanel(new GridLayout(3, 1, 0, 7)); heading.setOpaque(false);
        JLabel mark = new JLabel("HÀNH TRÌNH  ·  THIẾT LẬP LẦN ĐẦU", SwingConstants.CENTER);
        mark.setForeground(BLUE); mark.setFont(new Font("SansSerif", Font.BOLD, 12));
        JLabel title = new JLabel("Tạo tài khoản quản trị viên", SwingConstants.CENTER);
        title.setForeground(INK); title.setFont(new Font("SansSerif", Font.BOLD, 24));
        JLabel hint = new JLabel("Tài khoản này sẽ quản lý tour, nhân sự và quyền truy cập.", SwingConstants.CENTER);
        hint.setForeground(MUTED);
        heading.add(mark); heading.add(title); heading.add(hint);
        JTextField username = field(), email = field();
        JPasswordField password = new JPasswordField(); styleField(password);
        JPanel fields = new JPanel(new GridLayout(3, 1, 0, 9)); fields.setOpaque(false);
        fields.add(labelled("Tên đăng nhập", username));
        fields.add(labelled("Email", email));
        fields.add(labelled("Mật khẩu (tối thiểu " + services.getConfig().getPasswordMinLength() + " ký tự, gồm chữ và số)", password));
        JButton create = primaryButton("Tạo quản trị viên và tiếp tục");
        create.addActionListener(e -> safe(() -> {
            String rawPassword = new String(password.getPassword());
            new PasswordPolicy(services.getConfig().getPasswordMinLength(), true).Validate(rawPassword);
            UserAccount admin = services.accounts().CreateAccount(new TourSystem.Business.ModuleC.AccountDto(
                    null, username.getText().trim(), rawPassword, null, services.getRole(RoleType.ADMIN).getId(), email.getText().trim()));
            account = services.auth().Login(admin.getUsername(), rawPassword);
            role = SessionContext.getInstance().getCurrentRole();
            showDashboard();
        }));
        card.add(heading, BorderLayout.NORTH); card.add(fields, BorderLayout.CENTER); card.add(create, BorderLayout.SOUTH);
        backdrop.add(card); root.add(backdrop, BorderLayout.CENTER);
        root.revalidate(); root.repaint(); frame.setVisible(true);
    }

    private void login(String username, String password) {
        try {
            account = services.auth().Login(username, password);
            role = SessionContext.getInstance().getCurrentRole();
            showDashboard();
        } catch (RuntimeException ex) {
            error(ex);
        }
    }

    private void register() {
        JDialog dialog = new JDialog(frame, "Tạo tài khoản khách hàng", true);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        JPanel content = new JPanel(new BorderLayout(0, 16));
        content.setBorder(new EmptyBorder(20, 22, 18, 22));
        JLabel heading = new JLabel("Đăng ký tài khoản khách hàng");
        heading.setFont(new Font("SansSerif", Font.BOLD, 20)); heading.setForeground(INK);
        JPanel fields = new JPanel(new GridLayout(8, 2, 10, 8));
        String[] labels = {"Tên đăng nhập", "Mật khẩu", "Email", "Họ và tên", "Số điện thoại",
                "Ngày sinh (yyyy-MM-dd, có thể bỏ trống)", "Địa chỉ", "Số định danh"};
        JTextField[] inputs = new JTextField[labels.length];
        for (int i = 0; i < labels.length; i++) {
            fields.add(new JLabel(labels[i]));
            inputs[i] = i == 1 ? new JPasswordField() : new JTextField();
            styleField(inputs[i]);
            fields.add(inputs[i]);
        }
        JLabel errorText = new JLabel(" ");
        errorText.setForeground(new Color(190, 45, 55));
        JPanel footer = new JPanel(new BorderLayout(0, 10)); footer.setOpaque(false);
        footer.add(errorText, BorderLayout.NORTH);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); buttons.setOpaque(false);
        JButton cancel = secondaryButton("Hủy");
        JButton submit = primaryButton("Tạo tài khoản");
        buttons.add(cancel); buttons.add(submit); footer.add(buttons, BorderLayout.SOUTH);
        cancel.addActionListener(e -> dialog.dispose());
        submit.addActionListener(e -> {
            try {
                String[] values = new String[inputs.length];
                for (int i = 0; i < inputs.length; i++) values[i] = inputs[i] instanceof JPasswordField passwordField
                        ? new String(passwordField.getPassword()).trim() : inputs[i].getText().trim();
                LocalDateTime dob = values[5].isBlank() ? null : LocalDate.parse(values[5]).atStartOfDay();
                UserAccount created = services.auth().Register(new RegisterDto(values[0], values[1], values[2], values[3],
                        values[4], dob, values[6], values[7]));
                dialog.dispose();
                JOptionPane.showMessageDialog(frame, "Tài khoản " + created.getUsername() + " đã được tạo. Bạn có thể đăng nhập.",
                        "Đăng ký thành công", JOptionPane.INFORMATION_MESSAGE);
            } catch (RuntimeException ex) {
                errorText.setText(ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage());
            }
        });
        content.add(heading, BorderLayout.NORTH); content.add(fields, BorderLayout.CENTER); content.add(footer, BorderLayout.SOUTH);
        dialog.setContentPane(content);
        dialog.getRootPane().setDefaultButton(submit);
        dialog.setMinimumSize(new Dimension(620, 500));
        dialog.pack(); dialog.setLocationRelativeTo(frame); dialog.setVisible(true);
    }

    private void resetPassword() {
        String[] initial = form("Khôi phục mật khẩu", "Tên đăng nhập");
        if (initial == null) return;
        try {
            services.passwordReset().RequestPasswordReset(initial[0]);
            JOptionPane.showMessageDialog(frame,
                    "Mã khôi phục đã được ghi vào thư mục thông báo: " + services.getConfig().getOutboxPath(),
                    "Kiểm tra thông báo", JOptionPane.INFORMATION_MESSAGE);
            String[] finish = form("Xác nhận khôi phục", "Tên đăng nhập", "Mã xác nhận", "Mật khẩu mới");
            if (finish == null) return;
            services.passwordReset().ConfirmPasswordReset(finish[0], finish[1], finish[2]);
            JOptionPane.showMessageDialog(frame, "Mật khẩu đã được cập nhật.", "Thành công", JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException ex) {
            error(ex);
        }
    }

    private void showDashboard() {
        root.removeAll();
        root.setBackground(CANVAS);
        JPanel shell = new JPanel(new BorderLayout());
        shell.setBackground(CANVAS);
        currentPage = "home";
        shell.add(buildSidebar(), BorderLayout.WEST);
        JPanel right = new JPanel(new BorderLayout());
        right.setBackground(CANVAS);
        right.add(buildTopbar(), BorderLayout.NORTH);
        pageHost.setBackground(CANVAS);
        pageHost.setBorder(new EmptyBorder(28, 34, 30, 34));
        right.add(pageHost, BorderLayout.CENTER);
        shell.add(right, BorderLayout.CENTER);
        root.add(shell, BorderLayout.CENTER);
        showPage("home");
        root.revalidate();
        root.repaint();
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setBackground(NAVY);
        sidebar.setPreferredSize(new Dimension(242, 0));
        sidebar.setBorder(new EmptyBorder(24, 16, 20, 16));
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        JLabel logo = new JLabel("✦  HÀNH TRÌNH");
        logo.setFont(new Font("SansSerif", Font.BOLD, 17));
        logo.setForeground(Color.WHITE);
        logo.setBorder(new EmptyBorder(4, 10, 34, 8));
        sidebar.add(logo);
        JLabel section = new JLabel("KHÔNG GIAN LÀM VIỆC");
        section.setFont(new Font("SansSerif", Font.BOLD, 10));
        section.setForeground(new Color(152, 173, 195));
        section.setBorder(new EmptyBorder(0, 10, 11, 0));
        sidebar.add(section);

        addNav(sidebar, "Tổng quan", "home");
        if (role != null) switch (role.getName()) {
            case CUSTOMER -> {
                addNav(sidebar, "Khám phá tour", "tours");
                addNav(sidebar, "Booking của tôi", "bookings");
            }
            case ADMIN -> {
                addNav(sidebar, "Danh mục tour", "tours");
                addNav(sidebar, "Booking", "admin-bookings");
                addNav(sidebar, "Tài khoản", "accounts");
                addNav(sidebar, "Nhật ký truy cập", "logs");
                addNav(sidebar, "Báo cáo", "reports");
            }
            case OPERATOR -> {
                addNav(sidebar, "Lịch khởi hành", "departures");
                addNav(sidebar, "Kế hoạch & khách", "plans");
                addNav(sidebar, "Hướng dẫn viên & xe", "resources");
                addNav(sidebar, "Đối tác & dịch vụ", "services");
                addNav(sidebar, "Sự cố", "incidents");
            }
            case GUIDE -> {
                addNav(sidebar, "Tiến độ chuyến", "progress");
                addNav(sidebar, "Báo cáo sự cố", "incidents");
            }
        }
        sidebar.add(Box.createVerticalGlue());
        addNav(sidebar, "Đổi mật khẩu", "password");
        JLabel version = new JLabel("TOUR OPERATIONS  •  1.0");
        version.setFont(new Font("SansSerif", Font.PLAIN, 10));
        version.setForeground(new Color(152, 173, 195));
        version.setBorder(new EmptyBorder(18, 10, 0, 0));
        sidebar.add(version);
        return sidebar;
    }

    private void addNav(JPanel sidebar, String label, String key) {
        JButton button = new JButton(label);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setForeground(Color.WHITE);
        button.setFont(new Font("SansSerif", Font.PLAIN, 13));
        button.setBackground(currentPage.equals(key) ? new Color(48, 72, 99) : NAVY);
        button.setBorder(new EmptyBorder(11, 12, 11, 12));
        button.setFocusPainted(false);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        button.addActionListener(e -> showPage(key));
        sidebar.add(button);
        sidebar.add(Box.createVerticalStrut(4));
    }

    private JPanel buildTopbar() {
        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(Color.WHITE);
        top.setBorder(new EmptyBorder(14, 30, 14, 28));
        JLabel app = new JLabel("Tour Operations");
        app.setFont(new Font("SansSerif", Font.BOLD, 13));
        app.setForeground(INK);
        JPanel user = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        user.setOpaque(false);
        JLabel name = new JLabel(account == null ? "" : account.getUsername()
                + "  ·  " + (role == null ? "" : role.getName()));
        name.setForeground(MUTED);
        JButton logout = linkButton("Đăng xuất");
        logout.addActionListener(e -> {
            services.auth().Logout();
            account = null;
            role = null;
            showLogin();
        });
        user.add(name);
        user.add(logout);
        top.add(app, BorderLayout.WEST);
        top.add(user, BorderLayout.EAST);
        return top;
    }

    private void showPage(String key) {
        currentPage = key;
        pageHost.removeAll();
        try {
            switch (key) {
                case "tours" -> showTours();
                case "bookings" -> showBookings();
                case "admin-bookings" -> showAllBookings();
                case "accounts" -> showAccounts();
                case "logs" -> showLogs();
                case "reports" -> showReports();
                case "departures" -> showDepartures();
                case "plans" -> showPlans();
                case "resources" -> showResources();
                case "services" -> showServices();
                case "incidents" -> showIncidents();
                case "progress" -> showProgress();
                case "password" -> showPassword();
                default -> showHome();
            }
        } catch (RuntimeException ex) {
            showHome();
            error(ex);
        }
        pageHost.revalidate();
        pageHost.repaint();
        root.revalidate();
        root.repaint();
    }

    private void showHome() {
        String greeting = switch (role.getName()) {
            case CUSTOMER -> "Sẵn sàng cho chuyến đi tiếp theo?";
            case ADMIN -> "Tổng quan hoạt động hệ thống";
            case OPERATOR -> "Điều hành các chuyến đi";
            case GUIDE -> "Theo dõi hành trình được phân công";
        };
        JPanel page = pageHeading("Xin chào, " + safe(account.getUsername()), greeting);
        JPanel cards = new JPanel(new GridLayout(1, 3, 16, 0));
        cards.setOpaque(false);
        switch (role.getName()) {
            case CUSTOMER -> {
                int tours = services.tours().SearchTours("").size();
                int bookings = services.bookings().GetBookingsByCustomer(account.getPersonId()).size();
                cards.add(metricCard("TOUR ĐANG CÓ", String.valueOf(tours), "Khám phá các hành trình"));
                cards.add(metricCard("BOOKING CỦA BẠN", String.valueOf(bookings), "Xem trạng thái đặt chỗ"));
                cards.add(metricCard("TÀI KHOẢN", "Hoạt động", "Đặt chỗ và quản lý thanh toán"));
                addQuickButton(cards, "Tìm tour phù hợp", "tours");
            }
            case ADMIN -> {
                cards.add(metricCard("DANH MỤC TOUR", String.valueOf(services.tours().SearchTours("").size()), "Quản lý sản phẩm du lịch"));
                cards.add(metricCard("TÀI KHOẢN", String.valueOf(services.accounts().searchAccounts("").size()), "Phân quyền và trạng thái"));
                cards.add(metricCard("BÁO CÁO", "Sẵn sàng", "Doanh thu và thống kê booking"));
            }
            case OPERATOR -> {
                List<TourDeparture> all = services.departures().getDepartures();
                long upcoming = all.stream().filter(d -> d.getStartDate().isAfter(LocalDate.now())).count();
                long active = all.stream().filter(d -> d.getStatus() == DepartureStatus.IN_PROGRESS).count();
                cards.add(metricCard("TỔNG CHUYẾN", String.valueOf(all.size()), "Toàn bộ lịch khởi hành"));
                cards.add(metricCard("SẮP KHỞI HÀNH", String.valueOf(upcoming), "Các chuyến trong tương lai"));
                cards.add(metricCard("ĐANG DIỄN RA", String.valueOf(active), "Chuyến cần theo dõi"));
            }
            case GUIDE -> {
                List<GuideAssignment> assigned = services.guideAssignments().getGuideSchedule(account.getPersonId());
                cards.add(metricCard("LỊCH ĐƯỢC GIAO", String.valueOf(assigned.size()), "Các chuyến trong lịch hướng dẫn"));
                cards.add(metricCard("HỒ SƠ", "Sẵn sàng", "Ghi nhận tiến độ chuyến đi"));
                cards.add(metricCard("HỖ TRỢ", "Sự cố", "Báo cáo nhanh từ hành trình"));
            }
        }
        page.add(cards, BorderLayout.CENTER);
        JLabel hint = new JLabel("Chọn một mục ở thanh bên để bắt đầu.");
        hint.setForeground(MUTED);
        hint.setBorder(new EmptyBorder(22, 2, 0, 0));
        page.add(hint, BorderLayout.SOUTH);
        pageHost.add(page, BorderLayout.CENTER);
    }

    private void addQuickButton(JPanel parent, String label, String pageKey) {
        JButton button = primaryButton(label);
        button.addActionListener(e -> showPage(pageKey));
        parent.add(button);
    }

    private void showTours() {
        JPanel table = tablePage("Danh mục tour", role.getName() == RoleType.CUSTOMER
                ? "Tìm hành trình và chọn lịch khởi hành phù hợp." : "Quản lý sản phẩm, giá và sức chứa.");
        JTextField search = field();
        search.setPreferredSize(new Dimension(240, 36));
        JButton find = secondaryButton("Tìm kiếm");
        JButton refresh = secondaryButton("Làm mới");
        JPanel actions = actionBar();
        actions.add(search);
        actions.add(find);
        actions.add(refresh);
        JTable grid = table(new String[]{"Mã tour", "ID hệ thống", "Tên tour", "Thời lượng", "Giá từ", "Sức chứa", "Trạng thái"});
        Runnable load = () -> {
            tourRows = services.tours().SearchTours(search.getText());
            if (role.getName() == RoleType.CUSTOMER) tourRows = tourRows.stream().filter(Tour::IsBookable).toList();
            DefaultTableModel model = (DefaultTableModel) grid.getModel();
            model.setRowCount(0);
            for (Tour t : tourRows) model.addRow(new Object[]{t.getTourCode(), t.getId(), t.getName(),
                    t.getDurationDays() + " ngày", money(t.getBasePrice()), t.getMaxCapacity(), t.getStatus()});
        };
        find.addActionListener(e -> safe(load));
        refresh.addActionListener(e -> { search.setText(""); safe(load); });
        JButton details = secondaryButton("Xem chi tiết / lịch trình");
        details.addActionListener(e -> safe(() -> showTourDetails(selected(tourRows, grid))));
        actions.add(details);
        if (role.getName() == RoleType.CUSTOMER) {
            JButton book = primaryButton("Đặt tour đã chọn");
            book.addActionListener(e -> safe(() -> createBooking(selected(tourRows, grid))));
            actions.add(Box.createHorizontalStrut(8));
            actions.add(book);
        } else if (role.getName() == RoleType.ADMIN) {
            JButton create = primaryButton("Thêm tour");
            JButton destination = secondaryButton("Thêm điểm đến");
            JButton pricing = secondaryButton("Sửa giá / sức chứa");
            JButton assign = secondaryButton("Gán điểm đến");
            JButton itinerary = secondaryButton("Thêm ngày lịch trình");
            JButton stop = secondaryButton("Ngừng kinh doanh");
            create.addActionListener(e -> safe(this::createTour));
            destination.addActionListener(e -> safe(this::createDestination));
            pricing.addActionListener(e -> safe(() -> editTour(selected(tourRows, grid))));
            assign.addActionListener(e -> safe(() -> assignDestinations(selected(tourRows, grid))));
            itinerary.addActionListener(e -> safe(() -> addItinerary(selected(tourRows, grid))));
            stop.addActionListener(e -> safe(() -> discontinueTour(selected(tourRows, grid))));
            actions.add(create);
            actions.add(destination);
            actions.add(pricing);
            actions.add(assign);
            actions.add(itinerary);
            actions.add(stop);
        }
        table.add(tableBody(actions, new JScrollPane(grid)), BorderLayout.CENTER);
        pageHost.add(table, BorderLayout.CENTER);
        safe(load);
    }

    private void createBooking(Tour tour) {
        List<TourDeparture> open = services.getDepartureQueryService().getOpenDepartures().stream()
                .filter(d -> d.getTourId().equals(tour.getId())).toList();
        if (open.isEmpty()) throw new IllegalStateException("Tour này chưa có lịch khởi hành còn chỗ.");
        String[] choices = open.stream().map(d -> d.getId() + "  ·  " + d.getStartDate() + " – " + d.getEndDate()
                + "  ·  còn " + services.getDepartureQueryService().getAvailableSeats(d.getId()) + " chỗ").toArray(String[]::new);
        String choice = (String) JOptionPane.showInputDialog(frame, "Chọn lịch khởi hành", "Đặt tour · " + tour.getName(),
                JOptionPane.PLAIN_MESSAGE, null, choices, choices[0]);
        if (choice == null) return;
        String departureId = open.get(java.util.Arrays.asList(choices).indexOf(choice)).getId();
        String countValue = JOptionPane.showInputDialog(frame, "Số hành khách", "1");
        if (countValue == null) return;
        int count = Integer.parseInt(countValue.trim());
        if (count < 1 || count > 20) throw new IllegalArgumentException("Số hành khách phải từ 1 đến 20.");
        List<BookingPassenger> passengers = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            String[] data = form("Hành khách " + i, "Họ và tên", "Ngày sinh (yyyy-MM-dd)", "Loại khách (ADULT/CHILD/INFANT)",
                    "Số định danh (không bắt buộc)", "Yêu cầu đặc biệt (không bắt buộc)");
            if (data == null) return;
            passengers.add(new BookingPassenger(data[0], LocalDate.parse(data[1]).atStartOfDay(), data[3],
                    PassengerType.valueOf(data[2].trim().toUpperCase(Locale.ROOT)), data[4]));
        }
        Booking booking = services.bookings().CreateBooking(account.getPersonId(), departureId, passengers);
        JOptionPane.showMessageDialog(frame, "Đã tạo booking " + booking.getBookingCode()
                + ". Tiền cọc cần thanh toán: " + money(booking.getDepositRequired()) + " VND.",
                "Đặt tour thành công", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showTourDetails(Tour tour) {
        StringBuilder text = new StringBuilder()
                .append(tour.getName()).append("  ·  ").append(tour.getTourCode()).append("\n")
                .append("Giá cơ bản: ").append(money(tour.getBasePrice())).append(" VND\n")
                .append("Thời lượng: ").append(tour.getDurationDays()).append(" ngày\n")
                .append("Sức chứa: ").append(tour.getMaxCapacity()).append(" khách\n\n")
                .append(tour.getDescription() == null ? "" : tour.getDescription()).append("\n\n")
                .append("LỊCH TRÌNH\n");
        if (tour.getItinerary().isEmpty()) text.append("Chưa có lịch trình được cập nhật.");
        else for (ItineraryDay day : tour.getItinerary()) {
            text.append("Ngày ").append(day.getDayNo()).append(" · ").append(day.getTitle()).append("\n")
                    .append(day.getActivities()).append("\n");
            if (day.getMeals() != null && !day.getMeals().isBlank()) text.append("Ăn uống: ").append(day.getMeals()).append("\n");
            if (day.getAccommodation() != null && !day.getAccommodation().isBlank()) text.append("Lưu trú: ").append(day.getAccommodation()).append("\n");
            text.append("\n");
        }
        JTextArea content = new JTextArea(text.toString(), 20, 55);
        content.setEditable(false); content.setLineWrap(true); content.setWrapStyleWord(true);
        content.setFont(new Font("SansSerif", Font.PLAIN, 13));
        JOptionPane.showMessageDialog(frame, new JScrollPane(content), "Chi tiết tour", JOptionPane.PLAIN_MESSAGE);
    }

    private void createTour() {
        String[] v = form("Thêm tour mới", "Mã tour", "Tên tour", "Mô tả", "Số ngày", "Giá cơ bản (VND)", "Sức chứa");
        if (v == null) return;
        Tour tour = new Tour(v[0], v[1], v[2], Integer.parseInt(v[3]), new BigDecimal(v[4]), Integer.parseInt(v[5]));
        services.tours().AddTour(tour);
        done("Đã tạo tour " + tour.getTourCode() + ".");
        showPage("tours");
    }

    private void createDestination() {
        String[] v = form("Thêm điểm đến", "Tên điểm đến", "Quốc gia", "Khu vực", "Mô tả");
        if (v == null) return;
        Destination destination = services.destinations().AddDestination(new Destination(v[0], v[1], v[2], v[3]));
        done("Đã thêm điểm đến. ID: " + destination.getId());
    }

    private void editTour(Tour tour) {
        String[] v = form("Cập nhật giá và sức chứa · " + tour.getTourCode(), "Giá cơ bản (VND)", "Sức chứa");
        if (v == null) return;
        services.tours().SetPricingAndCapacity(tour.getId(), new BigDecimal(v[0]), Integer.parseInt(v[1]));
        showPage("tours");
    }

    private void assignDestinations(Tour tour) {
        String[] v = form("Gán điểm đến · " + tour.getTourCode(), "Danh sách ID điểm đến, cách nhau bằng dấu phẩy");
        if (v == null) return;
        List<String> ids = java.util.Arrays.stream(v[0].split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
        services.tours().AssignDestinations(tour.getId(), ids);
        done("Đã cập nhật điểm đến cho tour.");
    }

    private void addItinerary(Tour tour) {
        String[] v = form("Thêm ngày lịch trình · " + tour.getTourCode(), "Ngày số", "Tiêu đề", "Hoạt động",
                "Bữa ăn", "Nơi lưu trú");
        if (v == null) return;
        services.tours().AddItineraryDay(tour.getId(), new ItineraryDay(Integer.parseInt(v[0]), v[1], v[2], v[3], v[4]));
        done("Đã thêm ngày vào lịch trình.");
    }

    private void showAllBookings() {
        JPanel page = tablePage("Booking toàn hệ thống", "Tra cứu trạng thái đặt chỗ và giao dịch liên quan.");
        JPanel actions = actionBar();
        JButton refresh = secondaryButton("Làm mới");
        JButton history = primaryButton("Xem giao dịch");
        actions.add(refresh); actions.add(history);
        JTable grid = table(new String[]{"Mã booking", "ID khách hàng", "ID chuyến", "Trạng thái", "Khách", "Tổng tiền", "Ngày tạo"});
        Runnable load = () -> {
            List<Booking> rows = services.getBookingQueryService().getBookings(null);
            bookingRows = rows;
            DefaultTableModel model = (DefaultTableModel) grid.getModel(); model.setRowCount(0);
            for (Booking b : rows) model.addRow(new Object[]{b.getBookingCode(), b.getCustomerId(), b.getDepartureId(),
                    b.getStatus(), b.getPassengerCount(), money(b.getTotalAmount()), b.getCreatedAt().toLocalDate()});
        };
        refresh.addActionListener(e -> safe(load));
        history.addActionListener(e -> safe(() -> showTransactions(selected(bookingRows, grid))));
        page.add(tableBody(actions, new JScrollPane(grid)), BorderLayout.CENTER);
        pageHost.add(page, BorderLayout.CENTER); safe(load);
    }

    private void discontinueTour(Tour tour) {
        if (confirm("Ngừng kinh doanh tour " + tour.getTourCode() + "?")) {
            services.tours().DiscontinueTour(tour.getId());
            showPage("tours");
        }
    }

    private void showBookings() {
        JPanel page = tablePage("Booking của tôi", "Theo dõi trạng thái, thanh toán và quản lý chỗ đã đặt.");
        JPanel actions = actionBar();
        JButton refresh = secondaryButton("Làm mới");
        JButton pay = primaryButton("Thanh toán cọc");
        JButton cancel = secondaryButton("Hủy booking");
        JButton history = secondaryButton("Giao dịch");
        actions.add(refresh); actions.add(pay); actions.add(cancel); actions.add(history);
        JTable grid = table(new String[]{"Mã booking", "Mã chuyến", "Trạng thái", "Khách", "Tổng tiền", "Tiền cọc", "Ngày tạo"});
        Runnable load = () -> {
            bookingRows = services.bookings().GetBookingsByCustomer(account.getPersonId());
            DefaultTableModel model = (DefaultTableModel) grid.getModel(); model.setRowCount(0);
            for (Booking b : bookingRows) model.addRow(new Object[]{b.getBookingCode(), b.getDepartureId(), b.getStatus(),
                    b.getPassengerCount(), money(b.getTotalAmount()), money(b.getDepositRequired()), b.getCreatedAt().toLocalDate()});
        };
        refresh.addActionListener(e -> safe(load));
        pay.addActionListener(e -> safe(() -> payBooking(selected(bookingRows, grid))));
        cancel.addActionListener(e -> safe(() -> cancelBooking(selected(bookingRows, grid))));
        history.addActionListener(e -> safe(() -> showTransactions(selected(bookingRows, grid))));
        page.add(tableBody(actions, new JScrollPane(grid)), BorderLayout.CENTER);
        pageHost.add(page, BorderLayout.CENTER); safe(load);
    }

    private void payBooking(Booking booking) {
        BigDecimal due = services.payments().GetAmountDue(booking.getId());
        String amountText = JOptionPane.showInputDialog(frame, "Còn phải thanh toán " + money(due) + " VND\nSố tiền thanh toán",
                booking.getStatus() == BookingStatus.PENDING ? booking.getDepositRequired().toPlainString() : due.toPlainString());
        if (amountText == null) return;
        PaymentMethod method = (PaymentMethod) JOptionPane.showInputDialog(frame, "Phương thức thanh toán", "Thanh toán",
                JOptionPane.PLAIN_MESSAGE, null, PaymentMethod.values(), PaymentMethod.BANK_TRANSFER);
        if (method == null) return;
        BigDecimal amount = new BigDecimal(amountText.trim());
        PaymentTransaction transaction = booking.getStatus() == BookingStatus.PENDING
                ? services.payments().RecordDeposit(booking.getId(), amount, method)
                : services.payments().RecordAdditionalPayment(booking.getId(), amount, method);
        if (transaction.IsSuccess() && booking.getStatus() == BookingStatus.PENDING) {
            BigDecimal paid = services.payments().GetPaymentHistory(booking.getId()).stream().filter(PaymentTransaction::IsSuccess)
                    .map(PaymentTransaction::SignedAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            if (paid.compareTo(booking.getDepositRequired()) >= 0) services.bookings().ConfirmBooking(booking.getId());
        }
        done(transaction.IsSuccess() ? "Thanh toán thành công." : "Giao dịch chưa thành công: " + transaction.getFailureReason());
        showPage("bookings");
    }

    private void cancelBooking(Booking booking) {
        String reason = JOptionPane.showInputDialog(frame, "Lý do hủy booking");
        if (reason == null) return;
        services.bookings().CancelBooking(booking.getId(), account.getPersonId(), reason);
        done("Đã hủy booking.");
        showPage("bookings");
    }

    private void showTransactions(Booking booking) {
        List<PaymentTransaction> txs = services.payments().GetPaymentHistory(booking.getId());
        String[] columns = {"Mã giao dịch", "Loại", "Số tiền", "Trạng thái", "Phương thức"};
        Object[][] rows = txs.stream().map(tx -> new Object[]{tx.getId(), tx.getType(), money(tx.getAmount()), tx.getStatus(), tx.getMethod()})
                .toArray(Object[][]::new);
        showDataDialog("Giao dịch · " + booking.getBookingCode(), columns, rows);
    }

    private void showAccounts() {
        JPanel page = tablePage("Tài khoản", "Tìm, tạo và cập nhật quyền truy cập của nhân sự và khách hàng.");
        JPanel actions = actionBar();
        JTextField search = field(); search.setPreferredSize(new Dimension(210, 36));
        JButton find = secondaryButton("Tìm");
        JButton create = primaryButton("Tạo tài khoản");
        JButton update = secondaryButton("Cập nhật / gán vai trò");
        JButton toggle = secondaryButton("Khóa / mở khóa");
        actions.add(search); actions.add(find); actions.add(create); actions.add(update); actions.add(toggle);
        JTable grid = table(new String[]{"Tên đăng nhập", "Email", "Vai trò ID", "Hồ sơ ID", "Trạng thái", "Đăng nhập gần nhất"});
        Runnable load = () -> {
            accountRows = services.accounts().searchAccounts(search.getText());
            DefaultTableModel model = (DefaultTableModel) grid.getModel(); model.setRowCount(0);
            for (UserAccount a : accountRows) model.addRow(new Object[]{a.getUsername(), a.getEmail(), a.getRoleId(),
                    a.getPersonId(), a.getStatus(), a.getLastLoginAt()});
        };
        find.addActionListener(e -> safe(load));
        create.addActionListener(e -> safe(() -> {
            String[] v = form("Tạo tài khoản", "Tên đăng nhập", "Mật khẩu", "Email", "ID hồ sơ (có thể bỏ trống)");
            if (v == null) return;
            Role selectedRole = chooseRole(RoleType.CUSTOMER);
            if (selectedRole == null) return;
            UserAccount a = services.accounts().CreateAccount(new TourSystem.Business.ModuleC.AccountDto(
                    emptyNull(v[3]), v[0], v[1], null, selectedRole.getId(), v[2]));
            done("Đã tạo tài khoản " + a.getUsername() + "."); load.run();
        }));
        update.addActionListener(e -> safe(() -> {
            UserAccount a = selected(accountRows, grid);
            String[] v = form("Cập nhật tài khoản · " + a.getUsername(), "Email", "ID hồ sơ");
            if (v == null) return;
            Role current = services.getRoles().stream().filter(r -> r.getId().equals(a.getRoleId())).findFirst().orElse(null);
            Role selectedRole = chooseRole(current == null ? RoleType.CUSTOMER : current.getName());
            if (selectedRole == null) return;
            services.accounts().updateAccount(new TourSystem.Business.ModuleC.AccountDto(emptyNull(v[1]), a.getUsername(),
                    null, a.getId(), selectedRole.getId(), v[0])); load.run();
        }));
        toggle.addActionListener(e -> safe(() -> {
            UserAccount a = selected(accountRows, grid);
            if (a.isLocked()) services.accounts().unlockAccount(a.getId()); else services.accounts().lockAccount(a.getId());
            load.run();
        }));
        page.add(tableBody(actions, new JScrollPane(grid)), BorderLayout.CENTER);
        pageHost.add(page, BorderLayout.CENTER); safe(load);
    }

    private Role chooseRole(RoleType selectedType) {
        List<Role> roles = services.getRoles();
        String[] labels = roles.stream().map(r -> r.getName() + "  ·  " + r.getId()).toArray(String[]::new);
        int initial = 0;
        for (int i = 0; i < roles.size(); i++) if (roles.get(i).getName() == selectedType) initial = i;
        String selected = (String) JOptionPane.showInputDialog(frame, "Chọn vai trò", "Vai trò tài khoản",
                JOptionPane.PLAIN_MESSAGE, null, labels, labels.length == 0 ? null : labels[initial]);
        if (selected == null) return null;
        int index = java.util.Arrays.asList(labels).indexOf(selected);
        return index < 0 ? null : roles.get(index);
    }

    private void showLogs() {
        JPanel page = tablePage("Nhật ký truy cập", "Theo dõi sự kiện xác thực và thao tác trên hệ thống.");
        JPanel actions = actionBar();
        JTextField accountFilter = field(); accountFilter.setToolTipText("ID tài khoản"); accountFilter.setPreferredSize(new Dimension(220, 36));
        JButton filter = primaryButton("Lọc nhật ký"); actions.add(accountFilter); actions.add(filter);
        JTable grid = table(new String[]{"Thời điểm", "ID tài khoản", "Hành động", "Tài nguyên", "Kết quả"});
        Runnable load = () -> {
            logRows = services.accessLogs().QueryLogs(new TourSystem.Business.ModuleC.AccessLogCriteria(
                    emptyNull(accountFilter.getText()), null, null, null, null, null));
            DefaultTableModel model = (DefaultTableModel) grid.getModel(); model.setRowCount(0);
            for (AccessLog l : logRows) model.addRow(new Object[]{l.getTimestamp(), l.getAccountId(), l.getAction(), l.getResource(), l.isSuccess() ? "Thành công" : "Thất bại"});
        };
        filter.addActionListener(e -> safe(load));
        page.add(tableBody(actions, new JScrollPane(grid)), BorderLayout.CENTER);
        pageHost.add(page, BorderLayout.CENTER); safe(load);
    }

    private void showReports() {
        JPanel page = pageHeading("Báo cáo và thống kê", "Chọn khoảng ngày hoặc mã chuyến để tổng hợp dữ liệu.");
        JPanel filters = cardPanel();
        JTextField from = field(), to = field(), tour = field(), departure = field();
        filters.setLayout(new GridLayout(2, 4, 12, 8));
        filters.add(labelled("Từ ngày (yyyy-MM-dd)", from)); filters.add(labelled("Đến ngày (yyyy-MM-dd)", to));
        filters.add(labelled("Mã tour (tùy chọn)", tour)); filters.add(labelled("Mã chuyến (tùy chọn)", departure));
        JButton revenue = primaryButton("Báo cáo doanh thu");
        JButton stats = secondaryButton("Thống kê booking");
        JButton profit = secondaryButton("Lợi nhuận theo chuyến");
        JPanel buttons = actionBar(); buttons.add(revenue); buttons.add(stats); buttons.add(profit);
        revenue.addActionListener(e -> safe(() -> {
            ReportCriteria c = criteria(from, to, tour, departure);
            RevenueReport report = services.revenueReports().generateRevenueReport(c);
            Object[][] rows = report.getLines().stream().map(line -> new Object[]{line.getTourId(), money(line.getBookingValue()),
                    money(line.getCollectedAmount()), money(line.getRefundedAmount()), money(line.netCollected())}).toArray(Object[][]::new);
            showDataDialog("Báo cáo doanh thu", new String[]{"Mã tour", "Giá trị booking", "Đã thu", "Đã hoàn", "Thực thu"}, rows);
        }));
        stats.addActionListener(e -> safe(() -> {
            BookingStatisticsReport report = services.bookingStatistics().generateBookingStatistics(criteria(from, to, tour, departure));
            Object[][] rows = report.getItems().stream().map(s -> new Object[]{s.getStatus(), s.getBookingCount(), s.getPassengerCount(), s.getRatio() + "%"})
                    .toArray(Object[][]::new);
            showDataDialog("Thống kê booking · " + report.getTotalBookings() + " booking · " + report.getTotalPassengers() + " khách",
                    new String[]{"Trạng thái", "Số booking", "Số khách", "Tỷ lệ"}, rows);
        }));
        profit.addActionListener(e -> safe(() -> {
            if (emptyNull(departure.getText()) == null) throw new IllegalArgumentException("Nhập mã chuyến để tạo báo cáo lợi nhuận.");
            ProfitReport report = services.profitReports().generateDepartureProfitReport(criteria(from, to, tour, departure));
            Object[][] rows = report.getCostByType().entrySet().stream()
                    .map(entry -> new Object[]{entry.getKey(), money(entry.getValue())}).toArray(Object[][]::new);
            showDataDialog(report.summary() + "\nLợi nhuận tạm tính: " + money(report.calculateProfit()) + " VND",
                    new String[]{"Nhóm chi phí", "Số tiền"}, rows);
        }));
        page.add(filters, BorderLayout.CENTER); page.add(buttons, BorderLayout.SOUTH);
        pageHost.add(page, BorderLayout.CENTER);
    }

    private ReportCriteria criteria(JTextField from, JTextField to, JTextField tour, JTextField departure) {
        return new ReportCriteria(dateOrNull(from.getText()), dateOrNull(to.getText()), emptyNull(tour.getText()), emptyNull(departure.getText()));
    }

    private void showDepartures() {
        JPanel page = tablePage("Lịch khởi hành", "Tạo chuyến, theo dõi chỗ trống và cập nhật trạng thái điều hành.");
        JPanel actions = actionBar();
        JButton refresh = secondaryButton("Làm mới");
        JButton create = primaryButton("Tạo chuyến");
        JButton update = secondaryButton("Sửa lịch");
        JButton seats = secondaryButton("Xem chỗ trống");
        JButton ready = secondaryButton("Kiểm tra sẵn sàng");
        JButton markReady = secondaryButton("Đánh dấu READY");
        JButton start = secondaryButton("Bắt đầu");
        JButton complete = secondaryButton("Hoàn tất");
        JButton cancel = secondaryButton("Hủy chuyến");
        JButton postpone = secondaryButton("Hoãn chuyến");
        actions.add(refresh); actions.add(create); actions.add(update); actions.add(seats); actions.add(ready);
        actions.add(markReady); actions.add(start); actions.add(complete); actions.add(postpone); actions.add(cancel);
        JTable grid = table(new String[]{"ID chuyến", "ID tour", "Bắt đầu", "Kết thúc", "Trạng thái", "Chỗ", "Còn lại"});
        Runnable load = () -> {
            departureRows = services.departures().getDepartures();
            DefaultTableModel model = (DefaultTableModel) grid.getModel(); model.setRowCount(0);
            for (TourDeparture d : departureRows) model.addRow(new Object[]{d.getId(), d.getTourId(), d.getStartDate(), d.getEndDate(),
                    d.getStatus(), d.getCapacity(), services.getDepartureQueryService().getAvailableSeats(d.getId())});
        };
        refresh.addActionListener(e -> safe(load));
        create.addActionListener(e -> safe(() -> {
            String[] v = form("Tạo lịch khởi hành", "ID tour", "Ngày bắt đầu (yyyy-MM-dd)", "Ngày kết thúc (yyyy-MM-dd)", "Sức chứa", "Số khách tối thiểu");
            if (v == null) return;
            TourDeparture d = services.departures().createDeparture(new TourDeparture(v[0], LocalDate.parse(v[1]), LocalDate.parse(v[2]),
                    Integer.parseInt(v[3]), Integer.parseInt(v[4])));
            done("Đã tạo chuyến " + d.getId()); load.run();
        }));
        update.addActionListener(e -> safe(() -> {
            TourDeparture d = selected(departureRows, grid);
            String[] v = form("Cập nhật lịch · " + d.getId(), "Ngày bắt đầu mới (yyyy-MM-dd)", "Ngày kết thúc mới (yyyy-MM-dd)", "Sức chứa mới");
            if (v == null) return;
            services.departures().updateDeparture(d.getId(), LocalDate.parse(v[0]), LocalDate.parse(v[1]), Integer.parseInt(v[2])); load.run();
        }));
        seats.addActionListener(e -> safe(() -> {
            TourDeparture d = selected(departureRows, grid);
            info("Còn " + services.getDepartureQueryService().getAvailableSeats(d.getId()) + " chỗ trên chuyến " + d.getId());
        }));
        ready.addActionListener(e -> safe(() -> {
            TourDeparture d = selected(departureRows, grid);
            ReadinessResult result = services.departureWorkflow().checkReadiness(d.getId());
            info(result.isReady() ? "Chuyến đã sẵn sàng." : result.summary());
        }));
        markReady.addActionListener(e -> safe(() -> { services.departureWorkflow().markDepartureReady(selected(departureRows, grid).getId()); load.run(); }));
        start.addActionListener(e -> safe(() -> { services.departureWorkflow().startDeparture(selected(departureRows, grid).getId()); load.run(); }));
        complete.addActionListener(e -> safe(() -> { services.departureWorkflow().completeDeparture(selected(departureRows, grid).getId()); load.run(); }));
        postpone.addActionListener(e -> safe(() -> {
            TourDeparture d = selected(departureRows, grid);
            String[] v = form("Hoãn chuyến · " + d.getId(), "Ngày bắt đầu mới (yyyy-MM-dd)", "Ngày kết thúc mới (yyyy-MM-dd)", "Lý do");
            if (v == null) return;
            services.departureWorkflow().postponeDeparture(d.getId(), LocalDate.parse(v[0]), LocalDate.parse(v[1]), v[2]); load.run();
        }));
        cancel.addActionListener(e -> safe(() -> {
            TourDeparture d = selected(departureRows, grid);
            String reason = JOptionPane.showInputDialog(frame, "Lý do hủy chuyến");
            if (reason == null) return;
            services.departureWorkflow().changeDepartureStatus(d.getId(), DepartureStatus.CANCELLED, reason); load.run();
        }));
        page.add(tableBody(actions, new JScrollPane(grid)), BorderLayout.CENTER);
        pageHost.add(page, BorderLayout.CENTER); safe(load);
    }

    private void showPlans() {
        JPanel page = pageHeading("Kế hoạch và danh sách khách", "Lập manifest, tạo kế hoạch điều hành và chốt nguồn lực chuyến.");
        JPanel panel = cardPanel();
        panel.setLayout(new BorderLayout(0, 12));
        JPanel actions = actionBar();
        JTextField departureId = field(); departureId.setPreferredSize(new Dimension(330, 36));
        JButton manifest = secondaryButton("Xem danh sách khách");
        JButton viewPlan = secondaryButton("Xem nhu cầu kế hoạch");
        JButton create = primaryButton("Tạo kế hoạch chuyến");
        JButton finalize = secondaryButton("Chốt kế hoạch (ID)");
        JButton requirement = secondaryButton("Thêm nhu cầu (ID kế hoạch)");
        actions.add(label("Mã chuyến")); actions.add(departureId); actions.add(manifest); actions.add(viewPlan);
        actions.add(create); actions.add(finalize); actions.add(requirement);
        JTable grid = table(new String[]{"Họ tên", "Loại khách", "Số định danh", "Yêu cầu đặc biệt"});
        manifest.addActionListener(e -> safe(() -> {
            List<BookingPassenger> guests = services.operationPlans().buildTravelerManifest(departureId.getText().trim());
            DefaultTableModel model = (DefaultTableModel) grid.getModel(); model.setRowCount(0);
            for (BookingPassenger p : guests) model.addRow(new Object[]{p.getFullName(), p.getType(), p.getIdentityNo(), p.getSpecialRequest()});
        }));
        viewPlan.addActionListener(e -> safe(() -> {
            OperationPlan plan = services.operationPlans().getPlanByDeparture(departureId.getText().trim());
            if (plan == null) { info("Chuyến này chưa có kế hoạch điều hành."); return; }
            Object[][] rows = plan.getRequirements().stream().map(r -> new Object[]{r.getId(), r.getType(), r.getQuantity(),
                    r.getDescription(), r.isMandatory() ? "Bắt buộc" : "Tùy chọn", money(r.getEstimatedCost())}).toArray(Object[][]::new);
            showDataDialog("Kế hoạch " + plan.getId() + " · " + plan.getStatus() + " · " + plan.getTotalTravelers() + " khách",
                    new String[]{"ID nhu cầu", "Loại", "Số lượng", "Mô tả", "Mức độ", "Chi phí dự kiến"}, rows);
        }));
        create.addActionListener(e -> safe(() -> {
            OperationPlan plan = services.operationPlans().createOperationPlan(departureId.getText().trim());
            done("Đã tạo kế hoạch " + plan.getId() + " · " + plan.getTotalTravelers() + " khách.");
        }));
        finalize.addActionListener(e -> safe(() -> {
            String id = JOptionPane.showInputDialog(frame, "ID kế hoạch cần chốt");
            if (id == null) return;
            services.operationPlans().finalizeOperationPlan(id); done("Đã chốt kế hoạch.");
        }));
        requirement.addActionListener(e -> safe(() -> {
            String[] v = form("Thêm nhu cầu điều hành", "ID kế hoạch", "Loại (GUIDE/VEHICLE/LODGING/MEAL/OTHER)",
                    "Số lượng", "Mô tả", "Chi phí dự kiến (VND)", "Bắt buộc (true/false)");
            if (v == null) return;
            ResourceRequirement r = new ResourceRequirement(RequirementType.valueOf(v[1].trim().toUpperCase(Locale.ROOT)),
                    Integer.parseInt(v[2]), v[3], new BigDecimal(v[4]), Boolean.parseBoolean(v[5]));
            services.operationPlans().addRequirement(v[0], r); done("Đã thêm nhu cầu vào kế hoạch.");
        }));
        panel.add(actions, BorderLayout.NORTH); panel.add(new JScrollPane(grid), BorderLayout.CENTER);
        page.add(panel, BorderLayout.CENTER); pageHost.add(page, BorderLayout.CENTER);
    }

    private void showResources() {
        JPanel page = pageHeading("Hướng dẫn viên và phương tiện", "Quản lý danh sách nhân sự, xe và phân công cho chuyến khởi hành.");
        JPanel tabs = new JPanel(new BorderLayout());
        tabs.setBackground(Color.WHITE);
        tabs.setBorder(BorderFactory.createLineBorder(new Color(228, 235, 242)));
        JTabbedPane pane = new JTabbedPane();

        JPanel guidePanel = new JPanel(new BorderLayout(0, 10));
        guidePanel.setBorder(new EmptyBorder(14, 14, 14, 14));
        JPanel guideActions = actionBar();
        JButton addGuide = primaryButton("Thêm hướng dẫn viên");
        JTextField guideDeparture = field(); guideDeparture.setPreferredSize(new Dimension(235, 36));
        JButton assignGuide = secondaryButton("Phân công cho chuyến");
        JButton guideStatus = secondaryButton("Cập nhật trạng thái");
        JButton cancelGuide = secondaryButton("Hủy phân công");
        guideActions.add(addGuide); guideActions.add(label("Mã chuyến")); guideActions.add(guideDeparture);
        guideActions.add(assignGuide); guideActions.add(guideStatus); guideActions.add(cancelGuide);
        JTable guides = table(new String[]{"ID hướng dẫn viên", "Họ tên", "Giấy phép", "Ngôn ngữ", "Chuyên môn"});
        Runnable loadGuides = () -> {
            DefaultTableModel model = (DefaultTableModel) guides.getModel(); model.setRowCount(0);
            for (TourGuide g : services.guides().searchGuides("")) model.addRow(new Object[]{g.getId(), g.getFullName(),
                    g.getLicenseNo(), String.join(", ", g.getLanguages()), String.join(", ", g.getSpecialties())});
        };
        addGuide.addActionListener(e -> safe(() -> {
            String[] v = form("Thêm hướng dẫn viên", "Họ và tên", "Điện thoại", "Email", "Ngày sinh (yyyy-MM-dd)",
                    "Số giấy phép", "Ngôn ngữ (phân cách bằng dấu phẩy)", "Chuyên môn (phân cách bằng dấu phẩy)");
            if (v == null) return;
            TourGuide guide = new TourGuide(v[0], v[1], v[2], LocalDate.parse(v[3]).atStartOfDay(), v[4], csv(v[5]), csv(v[6]), GuideStatus.ACTIVE);
            services.guides().addGuide(guide); loadGuides.run();
        }));
        assignGuide.addActionListener(e -> safe(() -> {
            String guideId = selectedCell(guides, 0);
            GuideAssignment assignment = services.guideAssignments().assignGuide(guideDeparture.getText().trim(), guideId);
            done("Đã phân công hướng dẫn viên · " + assignment.getId());
        }));
        guideStatus.addActionListener(e -> safe(() -> {
            String id = selectedCell(guides, 0);
            TourGuide guide = services.guides().getGuide(id);
            GuideStatus status = (GuideStatus) JOptionPane.showInputDialog(frame, "Trạng thái hướng dẫn viên", "Cập nhật hồ sơ",
                    JOptionPane.PLAIN_MESSAGE, null, GuideStatus.values(), guide.getStatus());
            if (status != null) { services.guides().updateGuideStatus(id, status); loadGuides.run(); }
        }));
        cancelGuide.addActionListener(e -> safe(() -> {
            List<GuideAssignment> assignments = services.guideAssignments().getActiveAssignments(guideDeparture.getText().trim());
            if (assignments.isEmpty()) { info("Chuyến này không có phân công hướng dẫn viên đang hoạt động."); return; }
            String[] choices = assignments.stream().map(a -> a.getId() + "  ·  " + a.getGuideId()).toArray(String[]::new);
            String choice = (String) JOptionPane.showInputDialog(frame, "Chọn phân công cần hủy", "Hủy phân công",
                    JOptionPane.PLAIN_MESSAGE, null, choices, choices[0]);
            if (choice != null) {
                String id = assignments.get(java.util.Arrays.asList(choices).indexOf(choice)).getId();
                services.guideAssignments().cancelGuideAssignment(id, "Hủy từ giao diện điều hành");
                done("Đã hủy phân công hướng dẫn viên.");
            }
        }));
        guidePanel.add(guideActions, BorderLayout.NORTH); guidePanel.add(new JScrollPane(guides), BorderLayout.CENTER);
        pane.addTab("Hướng dẫn viên", guidePanel);

        JPanel vehiclePanel = new JPanel(new BorderLayout(0, 10));
        vehiclePanel.setBorder(new EmptyBorder(14, 14, 14, 14));
        JPanel vehicleActions = actionBar();
        JButton addVehicle = primaryButton("Thêm phương tiện");
        JTextField vehicleDeparture = field(); vehicleDeparture.setPreferredSize(new Dimension(235, 36));
        JButton assignVehicle = secondaryButton("Phân công cho chuyến");
        JButton vehicleStatus = secondaryButton("Cập nhật xe");
        JButton cancelVehicle = secondaryButton("Hủy phân công");
        vehicleActions.add(addVehicle); vehicleActions.add(label("Mã chuyến")); vehicleActions.add(vehicleDeparture);
        vehicleActions.add(assignVehicle); vehicleActions.add(vehicleStatus); vehicleActions.add(cancelVehicle);
        JTable vehicles = table(new String[]{"ID phương tiện", "Biển số", "Loại xe", "Số ghế", "Trạng thái"});
        Runnable loadVehicles = () -> {
            DefaultTableModel model = (DefaultTableModel) vehicles.getModel(); model.setRowCount(0);
            for (Vehicle v : services.vehicles().getVehiclesByType(null)) model.addRow(new Object[]{v.getId(), v.getPlateNo(),
                    v.getVehicleType(), v.getPassengerSeats(), v.getStatus()});
        };
        addVehicle.addActionListener(e -> safe(() -> {
            String[] values = form("Thêm phương tiện", "Biển số", "Loại xe (MINIBUS/BUS/...) ", "Số ghế");
            if (values == null) return;
            VehicleType type = VehicleType.valueOf(values[1].trim().toUpperCase(Locale.ROOT));
            services.vehicles().addVehicle(new Vehicle(values[0], type, Integer.parseInt(values[2]), VehicleStatus.ACTIVE));
            loadVehicles.run();
        }));
        assignVehicle.addActionListener(e -> safe(() -> {
            String vehicleId = selectedCell(vehicles, 0);
            VehicleAssignment assignment = services.vehicleAssignments().assignVehicle(vehicleDeparture.getText().trim(), vehicleId);
            done("Đã phân công phương tiện · " + assignment.getId());
        }));
        vehicleStatus.addActionListener(e -> safe(() -> {
            String id = selectedCell(vehicles, 0);
            Vehicle vehicle = services.vehicles().getVehicle(id);
            VehicleStatus status = (VehicleStatus) JOptionPane.showInputDialog(frame, "Trạng thái phương tiện", "Cập nhật xe",
                    JOptionPane.PLAIN_MESSAGE, null, VehicleStatus.values(), vehicle.getStatus());
            if (status == null) return;
            String seats = JOptionPane.showInputDialog(frame, "Số ghế", String.valueOf(vehicle.getPassengerSeats()));
            if (seats != null) { services.vehicles().updateVehicle(id, Integer.parseInt(seats.trim()), status); loadVehicles.run(); }
        }));
        cancelVehicle.addActionListener(e -> safe(() -> {
            List<VehicleAssignment> assignments = services.vehicleAssignments().getActiveAssignments(vehicleDeparture.getText().trim());
            if (assignments.isEmpty()) { info("Chuyến này không có phân công phương tiện đang hoạt động."); return; }
            String[] choices = assignments.stream().map(a -> a.getId() + "  ·  " + a.getVehicleId()).toArray(String[]::new);
            String choice = (String) JOptionPane.showInputDialog(frame, "Chọn phân công cần hủy", "Hủy phân công",
                    JOptionPane.PLAIN_MESSAGE, null, choices, choices[0]);
            if (choice != null) services.vehicleAssignments().cancelVehicleAssignment(
                    assignments.get(java.util.Arrays.asList(choices).indexOf(choice)).getId());
        }));
        vehiclePanel.add(vehicleActions, BorderLayout.NORTH); vehiclePanel.add(new JScrollPane(vehicles), BorderLayout.CENTER);
        pane.addTab("Phương tiện", vehiclePanel);
        tabs.add(pane, BorderLayout.CENTER);
        page.add(tabs, BorderLayout.CENTER); pageHost.add(page, BorderLayout.CENTER);
        safe(loadGuides); safe(loadVehicles);
    }

    private static List<String> csv(String values) {
        return java.util.Arrays.stream(values.split(",")).map(String::trim).filter(v -> !v.isEmpty()).toList();
    }

    private void showServices() {
        JPanel page = pageHeading("Đối tác và dịch vụ", "Quản lý nhà cung cấp, dịch vụ du lịch và đặt dịch vụ cho chuyến.");
        JTabbedPane tabs = new JTabbedPane();

        JPanel partnerPanel = new JPanel(new BorderLayout(0, 10)); partnerPanel.setBorder(new EmptyBorder(12, 12, 12, 12));
        JPanel partnerActions = actionBar(); JButton addPartner = primaryButton("Thêm đối tác"); partnerActions.add(addPartner);
        JTable partnerTable = table(new String[]{"ID đối tác", "Tên", "Người liên hệ", "Điện thoại", "Email", "Trạng thái"});
        List<Partner> partners = new ArrayList<>();
        Runnable loadPartners = () -> {
            partners.clear(); partners.addAll(services.partners().searchPartners(""));
            DefaultTableModel model = (DefaultTableModel) partnerTable.getModel(); model.setRowCount(0);
            for (Partner p : partners) model.addRow(new Object[]{p.getId(), p.getName(), p.getContactPerson(), p.getPhone(), p.getEmail(), p.getStatus()});
        };
        addPartner.addActionListener(e -> safe(() -> {
            String[] v = form("Thêm đối tác", "Tên đối tác", "Người liên hệ", "Điện thoại", "Email");
            if (v == null) return;
            Partner created = services.partners().addPartner(new Partner(v[0], v[1], v[2], v[3], ActiveStatus.ACTIVE));
            done("Đã tạo đối tác. ID: " + created.getId()); loadPartners.run();
        }));
        partnerPanel.add(partnerActions, BorderLayout.NORTH); partnerPanel.add(new JScrollPane(partnerTable), BorderLayout.CENTER);
        tabs.addTab("Đối tác", partnerPanel);

        JPanel catalogPanel = new JPanel(new BorderLayout(0, 10)); catalogPanel.setBorder(new EmptyBorder(12, 12, 12, 12));
        JPanel catalogActions = actionBar();
        JButton addService = primaryButton("Thêm dịch vụ");
        JTextField departureForReservation = field(); departureForReservation.setPreferredSize(new Dimension(220, 36));
        JButton reserve = secondaryButton("Đặt cho chuyến");
        catalogActions.add(addService); catalogActions.add(label("Mã chuyến")); catalogActions.add(departureForReservation); catalogActions.add(reserve);
        JTable catalogTable = table(new String[]{"ID dịch vụ", "Tên dịch vụ", "Đối tác ID", "Đơn giá", "Mô tả", "Khả dụng"});
        List<TravelService> catalogRows = new ArrayList<>();
        Runnable loadCatalog = () -> {
            catalogRows.clear(); catalogRows.addAll(services.serviceCatalog().searchServices(""));
            DefaultTableModel model = (DefaultTableModel) catalogTable.getModel(); model.setRowCount(0);
            for (TravelService s : catalogRows) model.addRow(new Object[]{s.getId(), s.getName(), s.getPartnerId(), money(s.getUnitPrice()), s.getDescription(), s.isAvailable()});
        };
        addService.addActionListener(e -> safe(this::createTravelService));
        reserve.addActionListener(e -> safe(() -> {
            TravelService service = selected(catalogRows, catalogTable);
            String[] v = form("Đặt dịch vụ · " + service.getName(), "ID yêu cầu (nếu có)", "Số lượng",
                    "Ngày bắt đầu sử dụng (yyyy-MM-dd)", "Ngày kết thúc sử dụng (yyyy-MM-dd)");
            if (v == null) return;
            ServiceReservation reservation = services.serviceReservations().createServiceReservation(
                    departureForReservation.getText().trim(), service.getId(), emptyNull(v[0]), Integer.parseInt(v[1]),
                    LocalDate.parse(v[2]), LocalDate.parse(v[3]));
            done("Đã tạo yêu cầu đặt dịch vụ " + reservation.getId());
        }));
        catalogPanel.add(catalogActions, BorderLayout.NORTH); catalogPanel.add(new JScrollPane(catalogTable), BorderLayout.CENTER);
        tabs.addTab("Danh mục dịch vụ", catalogPanel);

        JPanel reservationPanel = new JPanel(new BorderLayout(0, 10)); reservationPanel.setBorder(new EmptyBorder(12, 12, 12, 12));
        JPanel reservationActions = actionBar(); JTextField reservationDeparture = field(); reservationDeparture.setPreferredSize(new Dimension(230, 36));
        JButton loadReservations = secondaryButton("Tải đặt dịch vụ");
        JButton confirmReservation = primaryButton("Xác nhận");
        JButton cancelReservation = secondaryButton("Hủy đặt");
        JButton recordCost = secondaryButton("Ghi nhận chi phí");
        reservationActions.add(label("Mã chuyến")); reservationActions.add(reservationDeparture); reservationActions.add(loadReservations);
        reservationActions.add(confirmReservation); reservationActions.add(cancelReservation); reservationActions.add(recordCost);
        JTable reservationsTable = table(new String[]{"ID đặt dịch vụ", "ID dịch vụ", "Số lượng", "Từ ngày", "Đến ngày", "Trạng thái", "Chi phí"});
        List<ServiceReservation> reservations = new ArrayList<>();
        Runnable loadReservationsAction = () -> {
            reservations.clear(); reservations.addAll(services.serviceReservations().getReservations(reservationDeparture.getText().trim()));
            DefaultTableModel model = (DefaultTableModel) reservationsTable.getModel(); model.setRowCount(0);
            for (ServiceReservation r : reservations) model.addRow(new Object[]{r.getId(), r.getServiceId(), r.getQuantity(),
                    r.getUsageFrom(), r.getUsageTo(), r.getStatus(), money(r.getTotalCost())});
        };
        loadReservations.addActionListener(e -> safe(loadReservationsAction));
        confirmReservation.addActionListener(e -> safe(() -> {
            services.serviceReservations().confirmServiceReservation(selected(reservations, reservationsTable).getId());
            loadReservationsAction.run();
        }));
        cancelReservation.addActionListener(e -> safe(() -> {
            services.serviceReservations().cancelServiceReservation(selected(reservations, reservationsTable).getId());
            loadReservationsAction.run();
        }));
        recordCost.addActionListener(e -> safe(() -> {
            ServiceReservation reservation = selected(reservations, reservationsTable);
            CostType type = (CostType) JOptionPane.showInputDialog(frame, "Loại chi phí", "Ghi nhận chi phí",
                    JOptionPane.PLAIN_MESSAGE, null, CostType.values(), CostType.ACTUAL);
            if (type == null) return;
            String[] v = form("Chi phí thực tế · " + reservation.getId(), "Số tiền (VND)", "Ghi chú");
            if (v == null) return;
            services.serviceReservations().recordServiceCost(reservation.getId(), type, new BigDecimal(v[0]), v[1]);
            loadReservationsAction.run();
        }));
        reservationPanel.add(reservationActions, BorderLayout.NORTH); reservationPanel.add(new JScrollPane(reservationsTable), BorderLayout.CENTER);
        tabs.addTab("Đặt dịch vụ", reservationPanel);

        page.add(tabs, BorderLayout.CENTER); pageHost.add(page, BorderLayout.CENTER);
        safe(loadPartners); safe(loadCatalog);
    }

    private void createTravelService() {
        ServiceDto.Kind kind = (ServiceDto.Kind) JOptionPane.showInputDialog(frame, "Loại dịch vụ", "Thêm dịch vụ",
                JOptionPane.PLAIN_MESSAGE, null, ServiceDto.Kind.values(), ServiceDto.Kind.LODGING);
        if (kind == null) return;
        String[] common = form("Thông tin dịch vụ · " + kind, "Tên dịch vụ", "ID đối tác", "Đơn giá (VND)", "Mô tả");
        if (common == null) return;
        ServiceDto dto;
        if (kind == ServiceDto.Kind.LODGING) {
            String[] detail = form("Thông tin lưu trú", "Loại phòng", "Số sao", "Số khách tối đa mỗi phòng");
            if (detail == null) return;
            dto = ServiceDto.lodging(common[0], common[1], new BigDecimal(common[2]), common[3], true, detail[0],
                    Integer.parseInt(detail[1]), Integer.parseInt(detail[2]));
        } else if (kind == ServiceDto.Kind.MEAL) {
            String[] detail = form("Thông tin dịch vụ ăn uống", "Loại bữa ăn", "Mô tả thực đơn");
            if (detail == null) return;
            dto = ServiceDto.meal(common[0], common[1], new BigDecimal(common[2]), common[3], true, detail[0], detail[1]);
        } else {
            String[] detail = form("Thông tin vận chuyển", "Loại phương tiện", "Tuyến đường", "Sức chứa");
            if (detail == null) return;
            dto = ServiceDto.transport(common[0], common[1], new BigDecimal(common[2]), common[3], true, detail[0], detail[1],
                    Integer.parseInt(detail[2]));
        }
        TravelService service = services.serviceCatalog().addService(dto);
        done("Đã thêm dịch vụ. ID: " + service.getId());
    }

    private void showProgress() {
        JPanel page = tablePage("Tiến độ chuyến", "Cập nhật hành trình và tra cứu nhật ký các chuyến được giao.");
        JPanel actions = actionBar();
        JButton refresh = secondaryButton("Lịch được giao");
        JButton update = primaryButton("Ghi nhận tiến độ");
        JButton logs = secondaryButton("Xem nhật ký chuyến");
        actions.add(refresh); actions.add(update); actions.add(logs);
        JTable grid = table(new String[]{"ID chuyến", "Bắt đầu", "Kết thúc", "Trạng thái phân công"});
        Runnable load = () -> {
            List<GuideAssignment> assignments = services.guideAssignments().getGuideSchedule(account.getPersonId());
            DefaultTableModel model = (DefaultTableModel) grid.getModel(); model.setRowCount(0);
            for (GuideAssignment a : assignments) {
                try {
                    TourDeparture d = services.getDepartureQueryService().getDeparture(a.getDepartureId());
                    model.addRow(new Object[]{d.getId(), d.getStartDate(), d.getEndDate(), a.getStatus()});
                } catch (RuntimeException ignored) { }
            }
        };
        refresh.addActionListener(e -> safe(load));
        update.addActionListener(e -> safe(() -> {
            String departure = selectedCell(grid, 0);
            String note = JOptionPane.showInputDialog(frame, "Nội dung cập nhật tiến độ");
            if (note != null) {
                services.tourProgress().updateTourProgress(departure, account.getPersonId(), note);
                done("Đã ghi nhận tiến độ chuyến.");
            }
        }));
        logs.addActionListener(e -> safe(() -> {
            String departure = selectedCell(grid, 0);
            progressRows = services.tourProgress().getProgressLogs(departure);
            Object[][] rows = progressRows.stream().map(log -> new Object[]{log.getRecordedAt(), log.getGuideId(), log.toLogLine()}).toArray(Object[][]::new);
            showDataDialog("Nhật ký tiến độ", new String[]{"Thời điểm", "Hướng dẫn viên", "Nội dung"}, rows);
        }));
        page.add(tableBody(actions, new JScrollPane(grid)), BorderLayout.CENTER);
        pageHost.add(page, BorderLayout.CENTER); safe(load);
    }

    private void showIncidents() {
        JPanel page = tablePage(role.getName() == RoleType.GUIDE ? "Báo cáo sự cố" : "Quản lý sự cố",
                "Tra cứu sự cố theo chuyến và cập nhật trạng thái xử lý.");
        JPanel actions = actionBar();
        JTextField departure = field(); departure.setPreferredSize(new Dimension(240, 36));
        JButton load = secondaryButton("Tải sự cố");
        JButton report = primaryButton("Báo cáo sự cố");
        JButton update = secondaryButton("Cập nhật trạng thái");
        actions.add(label("Mã chuyến")); actions.add(departure); actions.add(load); actions.add(report);
        if (role.getName() == RoleType.OPERATOR) actions.add(update);
        else load.setText("Sự cố tôi đã báo cáo");
        JTable grid = table(new String[]{"ID sự cố", "Mã chuyến", "Hướng dẫn viên", "Mức độ", "Trạng thái", "Mô tả"});
        Runnable refresh = () -> {
            incidentRows = role.getName() == RoleType.GUIDE
                    ? services.incidents().getMyIncidents(account.getPersonId())
                    : services.incidents().getIncidents(departure.getText().trim());
            DefaultTableModel model = (DefaultTableModel) grid.getModel(); model.setRowCount(0);
            for (TourIncident i : incidentRows) model.addRow(new Object[]{i.getId(), i.getDepartureId(), i.getReportedByGuideId(), i.getSeverity(), i.getStatus(), i.getDescription()});
        };
        load.addActionListener(e -> safe(refresh));
        report.addActionListener(e -> safe(() -> {
            if (role.getName() != RoleType.GUIDE) throw new AuthorizationException("Chỉ tài khoản hướng dẫn viên được báo cáo sự cố ở màn hình này.");
            String[] v = form("Báo cáo sự cố", "Mô tả", "Mức độ (LOW/MEDIUM/HIGH/CRITICAL)");
            if (v == null) return;
            TourIncident created = services.incidents().reportIncident(departure.getText().trim(), account.getPersonId(), v[0],
                    IncidentSeverity.valueOf(v[1].trim().toUpperCase(Locale.ROOT)));
            done("Đã ghi nhận sự cố " + created.getId() + "."); refresh.run();
        }));
        update.addActionListener(e -> safe(() -> {
            TourIncident incident = selected(incidentRows, grid);
            IncidentStatus status = (IncidentStatus) JOptionPane.showInputDialog(frame, "Trạng thái mới", "Cập nhật sự cố",
                    JOptionPane.PLAIN_MESSAGE, null, IncidentStatus.values(), incident.getStatus());
            if (status != null) { services.incidents().updateIncidentStatus(incident.getId(), status); refresh.run(); }
        }));
        page.add(tableBody(actions, new JScrollPane(grid)), BorderLayout.CENTER);
        pageHost.add(page, BorderLayout.CENTER);
    }

    private void showPassword() {
        JPanel page = pageHeading("Bảo mật tài khoản", "Cập nhật mật khẩu để giữ an toàn cho tài khoản của bạn.");
        JPanel card = cardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        JLabel prompt = label("Dùng mật khẩu mới đáp ứng chính sách bảo mật của hệ thống.");
        JButton change = primaryButton("Đổi mật khẩu");
        change.addActionListener(e -> safe(() -> {
            String[] v = form("Đổi mật khẩu", "Mật khẩu hiện tại", "Mật khẩu mới");
            if (v == null) return;
            services.auth().ChangePassword(v[0], v[1]); done("Mật khẩu đã được cập nhật.");
        }));
        card.add(prompt); card.add(Box.createVerticalStrut(16)); card.add(change);
        page.add(card, BorderLayout.CENTER); pageHost.add(page, BorderLayout.CENTER);
    }

    private JPanel pageHeading(String title, String subtitle) {
        JPanel page = new JPanel(new BorderLayout(0, 24));
        page.setOpaque(false);
        JPanel heading = new JPanel(); heading.setOpaque(false); heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel h = new JLabel(title); h.setFont(new Font("SansSerif", Font.BOLD, 26)); h.setForeground(INK);
        JLabel sub = new JLabel(subtitle); sub.setFont(new Font("SansSerif", Font.PLAIN, 13)); sub.setForeground(MUTED);
        sub.setBorder(new EmptyBorder(7, 0, 0, 0)); heading.add(h); heading.add(sub);
        page.add(heading, BorderLayout.NORTH);
        return page;
    }

    private JPanel tablePage(String title, String subtitle) {
        JPanel page = pageHeading(title, subtitle);
        page.setLayout(new BorderLayout(0, 20));
        JPanel heading = new JPanel(); heading.setOpaque(false); heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel h = new JLabel(title); h.setFont(new Font("SansSerif", Font.BOLD, 26)); h.setForeground(INK);
        JLabel sub = new JLabel(subtitle); sub.setFont(new Font("SansSerif", Font.PLAIN, 13)); sub.setForeground(MUTED);
        sub.setBorder(new EmptyBorder(7, 0, 0, 0)); heading.add(h); heading.add(sub);
        page.add(heading, BorderLayout.NORTH);
        return page;
    }

    private JPanel metricCard(String title, String value, String caption) {
        JPanel card = new JPanel(new BorderLayout(0, 12));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(228, 235, 242)),
                new EmptyBorder(20, 20, 20, 20)));
        JLabel k = new JLabel(title); k.setForeground(MUTED); k.setFont(new Font("SansSerif", Font.BOLD, 10));
        JLabel v = new JLabel(value); v.setForeground(INK); v.setFont(new Font("SansSerif", Font.BOLD, 27));
        JLabel c = new JLabel(caption); c.setForeground(MUTED); c.setFont(new Font("SansSerif", Font.PLAIN, 12));
        card.add(k, BorderLayout.NORTH); card.add(v, BorderLayout.CENTER); card.add(c, BorderLayout.SOUTH);
        return card;
    }

    private JPanel cardPanel() {
        JPanel card = new JPanel(); card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(228, 235, 242)),
                new EmptyBorder(20, 20, 20, 20)));
        return card;
    }

    private JPanel actionBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        bar.setOpaque(false); return bar;
    }

    private JPanel tableBody(JPanel actions, JComponent table) {
        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.setOpaque(false);
        body.add(actions, BorderLayout.NORTH);
        body.add(table, BorderLayout.CENTER);
        return body;
    }

    private JTable table(String[] columns) {
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable table = new JTable(model);
        table.setRowHeight(34);
        table.setFont(new Font("SansSerif", Font.PLAIN, 12));
        table.setForeground(INK);
        table.setSelectionBackground(new Color(220, 235, 255));
        table.setSelectionForeground(INK);
        table.setGridColor(new Color(235, 239, 244));
        table.setShowVerticalLines(false);
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 11));
        table.getTableHeader().setBackground(new Color(247, 249, 252));
        table.getTableHeader().setForeground(MUTED);
        table.setFillsViewportHeight(true);
        return table;
    }

    private <T> T selected(List<T> rows, JTable grid) {
        int index = grid.getSelectedRow();
        if (index < 0 || index >= rows.size()) throw new IllegalStateException("Hãy chọn một dòng trước.");
        return rows.get(grid.convertRowIndexToModel(index));
    }

    private String selectedCell(JTable grid, int column) {
        int row = grid.getSelectedRow();
        if (row < 0) throw new IllegalStateException("Hãy chọn một chuyến trước.");
        return String.valueOf(grid.getValueAt(row, column));
    }

    private void showDataDialog(String title, String[] columns, Object[][] rows) {
        JTable table = table(columns);
        DefaultTableModel model = (DefaultTableModel) table.getModel();
        for (Object[] row : rows) model.addRow(row);
        JScrollPane scroll = new JScrollPane(table); scroll.setPreferredSize(new Dimension(760, 360));
        JOptionPane.showMessageDialog(frame, scroll, title, JOptionPane.PLAIN_MESSAGE);
    }

    private String[] form(String title, String... labels) {
        JPanel panel = new JPanel(new GridLayout(labels.length, 2, 10, 10));
        panel.setBorder(new EmptyBorder(8, 4, 8, 4));
        JTextField[] fields = new JTextField[labels.length];
        for (int i = 0; i < labels.length; i++) {
            panel.add(new JLabel(labels[i]));
            fields[i] = labels[i].toLowerCase(Locale.ROOT).contains("mật khẩu") ? new JPasswordField() : field();
            styleField(fields[i]); panel.add(fields[i]);
        }
        int result = JOptionPane.showConfirmDialog(frame, panel, title, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) return null;
        String[] values = new String[fields.length];
        for (int i = 0; i < fields.length; i++) values[i] = fields[i] instanceof JPasswordField p
                ? new String(p.getPassword()).trim() : fields[i].getText().trim();
        return values;
    }

    private static JPanel labelled(String label, JComponent component) {
        JPanel panel = new JPanel(new BorderLayout(0, 5)); panel.setOpaque(false);
        JLabel caption = new JLabel(label); caption.setFont(new Font("SansSerif", Font.PLAIN, 12)); caption.setForeground(MUTED);
        panel.add(caption, BorderLayout.NORTH); panel.add(component, BorderLayout.CENTER); return panel;
    }

    private static JTextField field() {
        JTextField field = new JTextField(); styleField(field); return field;
    }

    private static void styleField(JTextField field) {
        field.setFont(new Font("SansSerif", Font.PLAIN, 13));
        field.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(218, 226, 235)),
                new EmptyBorder(8, 10, 8, 10)));
        field.setPreferredSize(new Dimension(180, 38));
    }

    private static JButton primaryButton(String text) {
        JButton button = new JButton(text); button.setBackground(BLUE); button.setForeground(Color.WHITE);
        button.setFocusPainted(false); button.setFont(new Font("SansSerif", Font.BOLD, 12));
        button.setBorder(new EmptyBorder(10, 16, 10, 16)); return button;
    }

    private static JButton secondaryButton(String text) {
        JButton button = new JButton(text); button.setBackground(Color.WHITE); button.setForeground(INK);
        button.setFocusPainted(false); button.setFont(new Font("SansSerif", Font.PLAIN, 12));
        button.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(218, 226, 235)),
                new EmptyBorder(9, 13, 9, 13))); return button;
    }

    private static JButton linkButton(String text) {
        JButton button = new JButton(text); button.setForeground(BLUE); button.setBackground(Color.WHITE);
        button.setFocusPainted(false); button.setBorder(new EmptyBorder(7, 4, 7, 4)); return button;
    }

    private static JLabel label(String text) { return new JLabel(text); }
    private static String safe(String value) { return value == null || value.isBlank() ? "bạn" : value; }
    private static String emptyNull(String text) { return text == null || text.isBlank() ? null : text.trim(); }
    private static LocalDate dateOrNull(String value) { return value == null || value.isBlank() ? null : LocalDate.parse(value.trim()); }
    private static String money(BigDecimal amount) { return amount == null ? "0" : String.format("%,.0f", amount); }

    private void safe(Runnable operation) {
        try { operation.run(); } catch (RuntimeException ex) { error(ex); }
    }

    private void done(String message) {
        JOptionPane.showMessageDialog(frame, message, "Đã cập nhật", JOptionPane.INFORMATION_MESSAGE);
    }

    private void info(String message) {
        JOptionPane.showMessageDialog(frame, message, "Thông tin", JOptionPane.INFORMATION_MESSAGE);
    }

    private boolean confirm(String message) {
        return JOptionPane.showConfirmDialog(frame, message, "Xác nhận", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    private void error(RuntimeException ex) {
        String message = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
        JOptionPane.showMessageDialog(frame, message, "Không thể hoàn tất thao tác", JOptionPane.ERROR_MESSAGE);
    }
}
