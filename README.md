# 🛍️ Fashion Shop TX1 - Nhóm 8

> **Đề tài:** Xây dựng website thương mại điện tử tích hợp trợ lý AI theo kiến trúc phân tầng sử dụng Spring Boot, MySQL và Qdrant cho cửa hàng thời trang  
> **Học phần:** Bài tập lớn / TX1  
> **Nhóm thực hiện:** Nhóm 8

---

## 🛠️ Công nghệ sử dụng
- **Backend:** Java 17, Spring Boot 3.2.5
- **Data Access:** JDBC thuần (`Connection`, `PreparedStatement`, `ResultSet`) theo kiến trúc phân tầng TX1
- **Database:** MySQL (MariaDB / XAMPP)
- **Frontend:** Thymeleaf template engine + Bootstrap 5.3.3 + Bootstrap Icons
- **Kiến trúc:** Layered Architecture: `Controller` → `Service` (Interface + Impl) → `DAO` (Interface + JDBC Impl) → `MySQL`

---

## 🚀 Hướng dẫn chạy nhanh cho thành viên nhóm

### 1. Chuẩn bị Cơ sở dữ liệu (MySQL)
1. Mở **XAMPP Control Panel** -> Bấm **Start** MySQL.
2. Mở trình duyệt vào **http://localhost/phpmyadmin**.
3. Vào tab **SQL**, mở file [`sql/fashion_shop.sql`](file:///sql/fashion_shop.sql), copy toàn bộ nội dung và bấm **Go** (Thực thi) để tạo database `fashion_shop` và nạp sẵn dữ liệu mẫu.

### 2. Cấu hình (`application.properties`)
File cấu hình tại `src/main/resources/application.properties` đã được đặt về cổng localhost mặc định:
```properties
# Server
server.port=8080

# Cấu hình MySQL mặc định
spring.datasource.url=jdbc:mysql://localhost:3306/fashion_shop?useSSL=false&serverTimezone=Asia/Ho_Chi_Minh&allowPublicKeyRetrieval=true
spring.datasource.username=root
spring.datasource.password=
```
*(Nếu MySQL máy bạn dùng cổng 3307 hoặc có đặt mật khẩu cho root, hãy chỉnh lại tương ứng).*

### 3. Khởi chạy ứng dụng
- **Cách 1 (IntelliJ IDEA):** Mở thư mục `FashionShopTX1` trong IntelliJ, tìm file `src/main/java/com/fashionshop/FashionShopApplication.java` và bấm nút **Run ▶️** (hoặc `Shift + F10`).
- **Cách 2 (Terminal):** Chạy lệnh:
  ```bash
  mvn spring-boot:run
  ```

---

## 🌐 Đường dẫn truy cập & Tài khoản demo

Truy cập hệ thống tại: **http://localhost:8080**

### Tài khoản mẫu (một shop, ba vai trò):
- 👑 **Quản trị viên (Admin):**
  - Username: `admin` | Password: `123456`
  - Quản trị hệ thống: tổng quan tài khoản, khóa/mở khóa, phân quyền và nhật ký hoạt động. Không quản lý hay xem đơn hàng, sản phẩm, tồn kho, danh mục, doanh thu trong khu vực Admin.
- 🏪 **Người bán (Seller):**
  - Username: `seller` | Password: `123456`
  - Kênh người bán: **http://localhost:8080/seller/dashboard**.
  - Quản lý sản phẩm, danh mục, tồn kho, xử lý đơn hàng và xem doanh thu shop.
- 👤 **Khách hàng (User):**
  - Username: `user1` (hoặc `user2`) | Password: `123456`
  - Đặt hàng, giỏ hàng tự tính tiền realtime, quản lý thông tin tài khoản và xem đơn hàng cá nhân.

### Cập nhật database đang dùng (không mất dữ liệu)
- Chạy riêng file `sql/add_seller_account.sql` trong phpMyAdmin để thêm tài khoản `seller` nếu chưa có.
- **Không import lại `sql/fashion_shop.sql` trên database đang dùng:** file khởi tạo đó có lệnh DROP TABLE.
- **Bắt buộc trước khi chạy bản Admin mới:** dừng ứng dụng, sao lưu DB và chạy `sql/upgrade_admin_accounts.sql` trong phpMyAdmin. Script thêm `users.locked`, `users.session_version` và bảng `admin_activity_logs`, không xóa dữ liệu và có thể chạy lại.
- Script thêm Seller không thay đổi tài khoản trùng tên. Nếu `seller` đã tồn tại nhưng không có quyền, dùng Admin tại `/admin/users` để cấp quyền cho tài khoản phù hợp.
- Cần migration ngay cả khi đã có tài khoản Seller. Các bảng `users` và `admin_activity_logs` cần dùng InnoDB để cập nhật tài khoản và ghi nhật ký trong một transaction.
- Khởi động lại ứng dụng sau khi cập nhật code; đăng nhập người bán để vào `/seller/dashboard`.

---

## 📌 Các chức năng chính đã hoàn thiện
1. **Khách hàng:**
   - Xem danh sách sản phẩm, chi tiết sản phẩm, lọc theo danh mục.
   - Giỏ hàng thông minh: Nút tăng/giảm số lượng tự động cập nhật tổng tiền và đồng bộ cơ sở dữ liệu theo thời gian thực (không cần bấm cập nhật thủ công).
   - Đặt hàng & thanh toán (checkout) với địa chỉ và thông tin người nhận.
   - Trang cá nhân (`/profile`): Cập nhật họ tên, số điện thoại, địa chỉ nhận hàng mặc định, đổi mật khẩu và xem thống kê đơn hàng.
   - Lịch sử đơn hàng (`/orders`): Theo dõi trạng thái đơn hàng (tiếng Việt), xem chi tiết hóa đơn của mình.
   - Đăng nhập/Đăng ký (`/login`, `/register`): Giao diện hiện đại, nút hiện/ẩn mật khẩu, nút 1 chạm điền nhanh tài khoản demo.
2. **Quản trị viên (Admin):**
   - Tổng quan (`/admin/dashboard`): Tổng tài khoản, số khách hàng/người bán/Admin, số tài khoản bị khóa và 5 hoạt động quản trị gần nhất. Không có số liệu kinh doanh hay trạng thái dịch vụ.
   - Tài khoản (`/admin/users`): Tìm theo tên/email, lọc vai trò/trạng thái, phân trang, xem thông tin, cấp/thu hồi quyền `SELLER` và khóa/mở khóa ngay trong danh sách. Không hiển thị mật khẩu, không xóa tài khoản, không cấp quyền Admin hoặc đổi quyền/khóa Admin.
   - Admin chỉ có 3 mục chính: Tổng quan hệ thống, Quản lý tài khoản (gồm phân quyền), Nhật ký hoạt động. Đường dẫn phân quyền cũ chuyển về danh sách tài khoản.
   - Nhật ký (`/admin/activities`): Người thực hiện, tài khoản tác động, hành động, trước/sau, thời gian và lý do. Tìm/lọc tối đa 200 bản ghi mới nhất; không có chức năng sửa/xóa.
   - Đổi quyền hoặc khóa/mở khóa cần lý do 3–500 ký tự, có CSRF và ghi nhật ký cùng một transaction. Nếu ghi nhật ký thất bại thì thay đổi tài khoản cũng rollback.
   - Khóa chặn đăng nhập mới và thu hồi các phiên cũ ở yêu cầu tiếp theo. Mở khóa không khôi phục phiên trước khi khóa; thay đổi quyền cũng buộc đăng nhập lại.
3. **Người bán (Seller):**
   - Dashboard (`/seller/dashboard`): Doanh thu đơn hoàn tất, đơn chờ xử lý, cảnh báo tồn kho ≤ 5.
   - Sản phẩm (`/seller/products`): Tìm kiếm, thêm/sửa, ngừng bán hoặc mở bán lại. Ngừng bán không xóa sản phẩm hay lịch sử đơn hàng; khách không thể đặt thêm sản phẩm đã ngừng bán.
   - Danh mục (`/seller/categories`): Thêm/sửa danh mục sản phẩm, thuộc nghiệp vụ người bán.
   - Đơn hàng (`/seller/orders`): Lọc trạng thái, xem chi tiết, xử lý theo luồng `PENDING → CONFIRMED → SHIPPING → COMPLETED`.
   - Chỉ hủy đơn `PENDING`/`CONFIRMED`; đơn đã hủy hoặc hoàn thành không được mở lại. Hủy đơn và hoàn kho trong cùng một transaction có khóa dòng để tránh hoàn kho hai lần.
   - Không có thao tác xóa đơn hàng. Toàn bộ URL sản phẩm/danh mục/đơn hàng cũ của Admin đã được gỡ, kể cả trang xem chi tiết đơn; chỉ Seller xử lý nghiệp vụ shop.

Phân quyền được kiểm tra ở backend cho toàn bộ `/admin/**` và `/seller/**`, không chỉ ẩn menu. Quyền được đọc lại từ DB mỗi yêu cầu quản trị; thao tác POST trong hai khu vực có token CSRF. Đăng ký công khai luôn tạo `USER`.

### Tách biệt mua hàng và quản lý
- Chỉ `USER` được dùng `/cart/**`, `/checkout` và `/orders/**`. Khách chưa đăng nhập được xem sản phẩm nhưng phải đăng nhập trước khi mua.
- `SELLER`/`ADMIN` có thể xem cửa hàng và AI chat, nhưng không có giỏ hàng, nút thêm giỏ hay đặt mua. Gửi request trực tiếp cũng bị chặn (403).
- Hồ sơ Seller/Admin giữ thông tin liên hệ và đổi mật khẩu; không hiển thị đơn mua cá nhân, chi tiêu, hạng thành viên hay địa chỉ giao hàng mặc định.
- Quyền được đọc lại từ DB khi xem cửa hàng hoặc mua hàng, nên tài khoản vừa được cấp quyền người bán không thể mua bằng phiên khách hàng cũ.

---

## 🧪 Kiểm thử (Unit Test)
Chạy kiểm thử:
```bash
mvn test
```
- Bộ test mới chạy độc lập với MySQL/Qdrant: `mvn -Dtest=ManagementAccessTest,StorefrontAccessTest,AdminAccountJdbcTest,SellerBusinessTest,SellerJdbcTest test`.
- Kiểm tra render Thymeleaf, đăng nhập theo vai trò, chặn truy cập chéo, CSRF, thu hồi quyền, validation và giữ lịch sử sản phẩm/đơn.
- Test JDBC dùng H2 trong bộ nhớ (MySQL mode): mua hàng, trừ/hoàn kho, hủy đồng thời và rollback khi cập nhật lỗi; không ghi vào database thật.
- Kiểm tra khóa tài khoản/chặn đăng nhập, phiên cũ không sống lại khi mở khóa, bảo vệ Admin, lý do bắt buộc, transaction tài khoản + nhật ký và xử lý khóa đồng thời.
- Hai bộ test cũ `ProductServiceTest`, `QdrantServiceTest` dùng Spring context và cấu hình môi trường trong `application.properties`.
