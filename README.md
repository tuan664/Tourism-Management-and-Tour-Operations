## Getting Started

Welcome to the VS Code Java world. Here is a guideline to help you get started to write Java code in Visual Studio Code.

## Folder Structure

The workspace contains two folders by default, where:

- `src`: the folder to maintain sources
- `lib`: the folder to maintain dependencies

Meanwhile, the compiled output files will be generated in the `bin` folder by default.

> If you want to customize the folder structure, open `.vscode/settings.json` and update the related settings there.

## Run tests

Requires a JDK with `java` and `javac` on `PATH`. In PowerShell, run:

```powershell
.\run-tests.ps1
```

The script compiles all source and test files into a temporary directory, runs the checks, and removes that directory afterward.

## Dependency Management

The `JAVA PROJECTS` view allows you to manage your dependencies. More details can be found [here](https://github.com/microsoft/vscode-java-dependency#manage-dependencies).

## Phân hệ A: Tour, booking và thanh toán

Phân hệ A quản lý danh mục tour và điểm đến, nhận booking cho các chuyến khởi hành, tính giá, thu tiền và hoàn tiền. Mã nguồn chính nằm trong `src/TourSystem/Domain/ModuleA` và `src/TourSystem/Business/ModuleA`.

### Domain

| Lớp | Vai trò | Liên kết dữ liệu |
|---|---|---|
| `Tour` | Thông tin tour, giá cơ bản, sức chứa, trạng thái, điểm đến và lịch trình | Chứa danh sách `ItineraryDay`; lưu điểm đến bằng các `DestinationId` |
| `Destination` | Thông tin điểm đến, quốc gia, khu vực và trạng thái hoạt động | Được `Tour` tham chiếu bằng ID |
| `ItineraryDay` | Nội dung lịch trình của một ngày trong tour | Được chứa trong danh sách lịch trình của `Tour` |
| `Booking` | Đơn đặt chỗ, trạng thái, tổng tiền, tiền cọc và thời hạn giữ chỗ | Lưu `CustomerId` và `DepartureId`; chứa danh sách `BookingPassenger` |
| `BookingPassenger` | Thông tin từng hành khách trong booking | Nằm trong `Booking`; có loại khách để áp dụng giá |
| `PaymentTransaction` | Giao dịch đặt cọc, thanh toán thêm hoặc hoàn tiền | Lưu `BookingId`; giao dịch hoàn tiền có thể lưu `RelatedTransactionId` |

Các lớp trên kế thừa `BaseEntity` để có ID và dấu thời gian tạo/cập nhật. `Customer` hiện được khai báo tại `Domain/ModuleC/Customer.java`; phân hệ A dùng ID khách hàng trong booking và dùng `CustomerService` để quản lý thông tin khách.

Liên kết với phân hệ B được biểu diễn bằng ID: `TourDeparture` của Module B lưu `TourId`, còn `Booking` lưu `DepartureId`. Vì vậy, đường liên hệ từ booking đến tour là `Booking → TourDeparture → Tour`. Các ID này là chuỗi, không phải tham chiếu đối tượng Java trực tiếp.

```mermaid
classDiagram
    Tour "1" *-- "0..*" ItineraryDay : lịch trình
    Tour "0..*" .. "0..*" Destination : destinationIds
    Tour "1" <-- "0..*" TourDeparture : tourId, Module B
    TourDeparture "1" <-- "0..*" Booking : departureId
    Customer "1" <-- "0..*" Booking : customerId, Module C
    Booking "1" *-- "0..*" BookingPassenger : hành khách
    Booking "1" <-- "0..*" PaymentTransaction : bookingId
    PaymentTransaction "0..1" --> "0..1" PaymentTransaction : relatedTransactionId
```

### Business và các liên kết

Các service nhận `IRepository<T>` để đọc/ghi dữ liệu. Business gọi hành vi của entity để áp dụng quy tắc, sau đó lưu thay đổi qua repository.

| Lớp / interface | Trách nhiệm và phụ thuộc chính |
|---|---|
| `DestinationService` / `IDestinationService` | Thêm, cập nhật, tìm kiếm và ngừng hoạt động điểm đến; kiểm tra tên điểm đến trùng trong cùng quốc gia |
| `TourService` / `ITourService` | Quản lý tour, lịch trình, giá và sức chứa; dùng `IDestinationService` để xác nhận điểm đến được gán đang hoạt động |
| `CustomerService` / `ICustomerService` | Quản lý và tìm khách hàng (`Domain.ModuleC.Customer`); dùng `IBookingQueryService` để lấy lịch sử booking |
| `BookingService` / `IBookingService` | Tạo, xác nhận, hủy và hoàn tất booking; dùng `IDepartureQueryService` của Contracts để kiểm tra chuyến và chỗ trống, `IPaymentQueryService` để kiểm tra tiền đã thu, `IPricingStrategy` để tính giá, và `AppConfig` cho thời gian giữ chỗ/tỷ lệ đặt cọc |
| `BookingQueryService` / `IBookingQueryService` | Truy vấn booking, hành khách, số chỗ đang giữ và booking theo chuyến/ngày/khách; được dùng bởi Module A và các module cần dữ liệu booking |
| `PaymentService` / `IPaymentService` | Ghi nhận đặt cọc/thanh toán thêm, cập nhật giao dịch, xem số tiền còn nợ và xử lý hoàn tiền; dùng `IPaymentGateway` để kết nối cổng thanh toán và `IRefundPolicy` để tính tiền hoàn. Đồng thời triển khai `IPaymentQueryService` để cung cấp số tiền đã thu cho `BookingService` |
| `BookingDepartureListener` | Nhận sự kiện chuyến khởi hành từ `IDepartureEventListener`; khi chuyến bị hủy/hoãn thì hủy booking và xử lý hoàn tiền, khi chuyến hoàn tất thì hoàn tất các booking đã xác nhận |

Các điểm có thể thay thế mà không đổi luồng chính:

- `IPricingStrategy`: `StandardPricingStrategy` tính giá cơ bản theo số hành khách; `ChildDiscountPricingStrategy` áp dụng mức giá theo loại hành khách.
- `IRefundPolicy`: `FullRefundPolicy` hoàn toàn bộ tiền đã thu; `TieredRefundPolicy` chọn tỷ lệ hoàn theo số ngày trước ngày khởi hành, cấu hình từ `AppConfig`.
- `IPaymentGateway`: ranh giới tích hợp cổng thanh toán; `GatewayResult` biểu diễn kết quả thành công/thất bại.

### Luồng nghiệp vụ chính

1. **Chuẩn bị tour:** tạo `Destination`, tạo `Tour`, gán các điểm đến còn hoạt động, thêm lịch trình và cấu hình giá/sức chứa.
2. **Tạo booking:** `BookingService` hỏi Module B về chuyến khởi hành và số chỗ; kiểm tra tour còn mở bán; dùng chiến lược giá; tạo booking `PENDING` và giữ chỗ trong khoảng thời gian cấu hình.
3. **Thanh toán và xác nhận:** `PaymentService` tạo giao dịch, gọi cổng thanh toán và lưu trạng thái. `BookingService.ConfirmBooking` chỉ xác nhận booking khi tổng tiền thanh toán thành công đạt ít nhất mức đặt cọc yêu cầu.
4. **Hủy và hoàn tiền:** booking được chuyển sang `CANCELLED`; `PaymentService` tính khoản hoàn theo chính sách, tạo giao dịch hoàn tiền và liên kết giao dịch hoàn với giao dịch thu tiền gốc khi có thể.
5. **Sự kiện chuyến:** `BookingDepartureListener` nối sự kiện từ Module B với xử lý booking và thanh toán của Module A.

### Sơ đồ phụ thuộc Business

```mermaid
flowchart LR
    TourService --> TourRepo[IRepository Tour]
    TourService --> DestinationService
    DestinationService --> DestinationRepo[IRepository Destination]
    CustomerService --> CustomerRepo[IRepository Customer]
    CustomerService --> BookingQuery[IBookingQueryService]
    BookingService --> BookingRepo[IRepository Booking]
    BookingService --> TourRepo
    BookingService --> DepartureQuery[IDepartureQueryService - Module B]
    BookingService --> PaymentQuery[IPaymentQueryService]
    BookingService --> Pricing[IPricingStrategy]
    PaymentService --> TransactionRepo[IRepository PaymentTransaction]
    PaymentService --> BookingRepo
    PaymentService --> Gateway[IPaymentGateway]
    PaymentService --> RefundPolicy[IRefundPolicy]
    PaymentService -. implements .-> PaymentQuery
    BookingDepartureListener --> BookingService
    BookingDepartureListener --> PaymentService
    BookingDepartureListener --> DepartureQuery
```

## Giao diện desktop

Ứng dụng có giao diện Java Swing kết nối trực tiếp với các service hiện có. Màn hình và thao tác được hiển thị theo vai trò đăng nhập: khách hàng tra cứu tour, đặt chỗ và thanh toán; quản trị viên quản lý tour, tài khoản, nhật ký và báo cáo; điều hành quản lý chuyến, kế hoạch và phân công; hướng dẫn viên cập nhật tiến độ và báo cáo sự cố.

Trong VS Code, mở `src/App.java` và chạy `App`. Có thể chọn chế độ console bằng tham số `--console`. Để chạy từ PowerShell:

```powershell
$sources = Get-ChildItem src -Recurse -Filter *.java | ForEach-Object FullName
javac -encoding UTF-8 -cp "lib/gson-2.10.1.jar" -d bin $sources
java -cp "bin;lib/gson-2.10.1.jar" App
```

Ở lần chạy đầu, ứng dụng yêu cầu tạo tài khoản quản trị viên. Quản trị viên có thể tạo thêm tài khoản theo vai trò; khách hàng có thể tự đăng ký từ màn hình đăng nhập. Mật khẩu quản trị viên không được đặt sẵn trong mã nguồn.
