# 📖 HƯỚNG DẪN CÀI ĐẶT VÀ CHẠY PROJECT - FASHION SHOP (NHÓM 8)

> **Đề tài:** Xây dựng website thương mại điện tử tích hợp trợ lý AI theo kiến trúc phân tầng sử dụng Spring Boot, MySQL và Qdrant cho cửa hàng thời trang  
> **Học phần:** Bài tập lớn / TX1  
> **Nhóm thực hiện:** Nhóm 8

---

## 💻 YÊU CẦU MÔI TRƯỜNG MÁY TÍNH
Trước khi chạy project, hãy đảm bảo máy tính đã cài đặt:
1. **Java JDK 17** trở lên (Khuyến nghị JDK 17 hoặc JDK 21).
2. **XAMPP** (hoặc MySQL Server / MySQL Workbench / DBeaver) để chạy cơ sở dữ liệu MySQL.
3. **IDE lập trình:** Khuyến nghị dùng **IntelliJ IDEA** (Community hoặc Ultimate) hoặc **Eclipse / VS Code**.
4. **Maven:** Đã được tích hợp sẵn trong IntelliJ IDEA (không cần cài thêm ngoài nếu dùng IntelliJ).

---

## 🚀 CÁC BƯỚC CÀI ĐẶT VÀ CHẠY PROJECT

### BƯỚC 1: Khởi động MySQL & Import Database

1. Mở phần mềm **XAMPP Control Panel**, nhấn **Start** tại mục **MySQL** (cổng mặc định thường là `3306`).
2. Mở trình duyệt web truy cập vào: **http://localhost/phpmyadmin**  
   *(Hoặc dùng MySQL Workbench / DBeaver / Navicat tùy thói quen)*.
3. Tạo cơ sở dữ liệu & nhập dữ liệu:
   - **Cách 1 (Nhanh nhất):** Chọn tab **SQL** trong phpMyAdmin, mở file:
     `FashionShopTX1/sql/fashion_shop.sql`
     sao chép toàn bộ nội dung và dán vào ô SQL rồi bấm **Go / Thực hiện**.
   - **Cách 2:** Nhấn **Import** trên phpMyAdmin -> Chọn tệp `FashionShopTX1/sql/fashion_shop.sql` -> Nhấn **Import**.
4. Sau khi import xong, bạn sẽ thấy cơ sở dữ liệu `fashion_shop` với 7 bảng:
   - `users` (người dùng & quản trị viên)
   - `categories` (danh mục sản phẩm)
   - `products` (sản phẩm thời trang)
   - `cart_items` (giỏ hàng)
   - `orders` (đơn hàng)
    - `order_details` (chi tiết đơn hàng)
    - `admin_activity_logs` (nhật ký quản trị tài khoản)

**Nếu đã có database:** dừng ứng dụng, sao lưu database và chạy `FashionShopTX1/sql/upgrade_admin_accounts.sql` để thêm cột khóa tài khoản, phiên truy cập và bảng nhật ký. Chạy thêm `FashionShopTX1/sql/add_seller_account.sql` nếu chưa có Seller. Không import lại `fashion_shop.sql` vì file đó có DROP TABLE. Các script bổ sung có thể chạy lại, không ghi đè quyền/trạng thái tài khoản có sẵn; Admin cấp quyền người bán tại `/admin/users`.

---

### BƯỚC 2: Kiểm tra cấu hình kết nối (`application.properties`)

Mở file:
📁 `FashionShopTX1/src/main/resources/application.properties`

Nội dung cấu hình mặc định đã được thiết lập sẵn cho môi trường chuẩn:
```properties
# Server Port
server.port=8080

# Cấu hình kết nối MySQL (Mặc định XAMPP: port 3306, user root, không mật khẩu)
spring.datasource.url=jdbc:mysql://localhost:3306/fashion_shop?useSSL=false&serverTimezone=Asia/Ho_Chi_Minh&allowPublicKeyRetrieval=true
spring.datasource.username=root
spring.datasource.password=
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver
```

> ⚠️ **LƯU Ý DÀNH CHO THÀNH VIÊN:**
> - Nếu MySQL trên máy bạn chạy cổng khác (ví dụ `3307`), hãy sửa `3306` thành cổng của bạn.
> - Nếu tài khoản `root` của bạn có mật khẩu, hãy điền vào sau `spring.datasource.password=mat_khau_cua_ban`.
> - Nếu cổng web `8080` bị trùng với ứng dụng khác, có thể đổi sang `server.port=8081`.

---

### BƯỚC 3: Mở project và Chạy ứng dụng

#### 🔹 Cách 1: Chạy bằng IntelliJ IDEA (Khuyến khích)
1. Mở **IntelliJ IDEA** -> Chọn **File** -> **Open** (hoặc *Open Project*).
2. Trỏ tới thư mục `FashionShopTX1` (nơi chứa file `pom.xml`).
3. Chờ IntelliJ tự động tải các thư viện Maven (thanh tiến trình ở góc dưới bên phải).
4. Tìm đến file khởi chạy chính theo đường dẫn:
   `src/main/java/com/fashionshop/FashionShopApplication.java`
5. Nhấp chuột phải vào file hoặc bấm biểu tượng **Run ▶️** màu xanh (hoặc phím tắt `Shift + F10`) để chạy.
6. Khi thấy dòng log thông báo `Started FashionShopApplication in ... seconds` là hệ thống đã khởi động thành công!

#### 🔹 Cách 2: Chạy bằng dòng lệnh Terminal / CMD
1. Mở cửa sổ **Terminal** hoặc **Command Prompt (CMD)** tại thư mục `FashionShopTX1`.
2. Gõ lệnh:
   ```bash
   mvn spring-boot:run
   ```

---

## 🌐 DANH SÁCH ĐƯỜNG DẪN & TÀI KHOẢN TRẢI NGHIỆM

Sau khi ứng dụng chạy thành công, mở trình duyệt web và truy cập:

- Trang chủ: `http://localhost:8080`.
- Khách hàng: `/products`, `/cart`, `/login`, `/register`, `/profile`, `/orders`.
- Admin: `/admin/dashboard` (tổng quan tài khoản), `/admin/users` (tìm kiếm, xem, phân quyền, khóa/mở khóa), `/admin/activities` (nhật ký). Phân quyền được gộp vào quản lý tài khoản, không có mục riêng.
- Người bán: `/seller/dashboard`, `/seller/products`, `/seller/categories`, `/seller/orders`.
- Toàn bộ URL sản phẩm/danh mục/đơn hàng cũ của Admin, kể cả xem chi tiết, đã được gỡ. Admin chỉ quản trị hệ thống; Seller không được quản lý tài khoản hay phân quyền.

---

### 🔑 TÀI KHOẢN DEMO CÓ SẴN TRONG CƠ SỞ DỮ LIỆU

- **Admin:** `admin / 123456` — quản trị tài khoản, quyền truy cập và nhật ký.
- **Người bán:** `seller / 123456` — quản lý sản phẩm, tồn kho và xử lý đơn của shop.
- **Khách hàng:** `user1 / 123456` hoặc `user2 / 123456` — mua hàng và xem đơn cá nhân.

Trang đăng nhập có ba nút điền nhanh tài khoản Admin, người bán và khách hàng. Tài khoản đăng ký mới luôn là khách hàng; chỉ Admin được cấp quyền người bán.

### Quy trình cho người bán
1. Đăng nhập `seller`, hệ thống chuyển đến `/seller/dashboard`.
2. Thêm/sửa sản phẩm tại `/seller/products`; dùng **Ngừng bán** thay vì xóa. Có thể mở bán lại trong form sửa.
3. Xem/lọc đơn tại `/seller/orders`; bấm mã đơn để xem chi tiết.
4. Cập nhật lần lượt: Chờ xử lý → Đã xác nhận → Đang giao hàng → Hoàn thành.
5. Có thể hủy khi đơn đang Chờ xử lý hoặc Đã xác nhận. Hệ thống hoàn kho một lần, giữ lịch sử và không cho mở lại đơn đã hủy/hoàn tất.
6. **Xem cửa hàng** chỉ dùng để kiểm tra giao diện/sản phẩm. Seller/Admin không được dùng giỏ hàng hay checkout; muốn mua thử, đăng xuất và dùng `user1`.
7. Hồ sơ người bán chỉ giữ thông tin liên hệ và đổi mật khẩu, không có thống kê mua sắm hay liên kết giỏ hàng cá nhân.
8. Quản lý danh mục sản phẩm tại `/seller/categories`.

### Quy trình cho Admin
1. Đăng nhập `admin`, mở `/admin/dashboard` để xem tổng quan tài khoản và nhật ký gần đây.
2. `/admin/users`: tìm theo tên/email, lọc vai trò/trạng thái, bấm tên đăng nhập để xem thông tin.
3. Khóa/mở khóa khách hàng hoặc Seller: nhập lý do 3–500 ký tự rồi xác nhận. Không thể khóa Admin. Không xóa dữ liệu liên quan của tài khoản.
4. Ngay trong `/admin/users`, cột **Vai trò / Phân quyền** cho phép cấp/thu hồi quyền Seller với lý do bắt buộc. Không thể cấp quyền Admin hoặc thay đổi Admin.
5. `/admin/activities`: tra cứu người thực hiện, đối tượng, hành động và lý do. Nhật ký chỉ đọc; lưu cùng transaction với thay đổi tài khoản.
6. Khóa chặn đăng nhập mới và thu hồi phiên cũ ở lần truy cập tiếp theo. Mở khóa hoặc đổi quyền yêu cầu đăng nhập lại, không phục hồi phiên cũ.

---

## 🏗️ KIẾN TRÚC PROJECT (DÙNG ĐỂ BÁO CÁO / THUYẾT MINH TX1)

Dự án được xây dựng chuẩn theo mô hình phân tầng **Layered Architecture** đáp ứng 100% yêu cầu TX1:
```text
Controller (Web Layer) 
    ⬇
Service Interface & Implementation (Business Logic Layer) 
    ⬇
DAO Interface & JDBC Implementation (Connection / PreparedStatement / ResultSet)
    ⬇
MySQL Database
```

- **Backend:** Java 17, Spring Boot 3.2.5.
- **Data Access:** JDBC thuần (`Connection`, `PreparedStatement`, `ResultSet`), không phụ thuộc Hibernate/JPA.
- **Frontend:** Server-side rendering với Thymeleaf kết hợp Bootstrap 5.3.3 và Bootstrap Icons.
- **Validation:** Kiểm tra hợp lệ 2 lớp (Client-side HTML5/JavaScript + Server-side Controller).
- **Xử lý nghiệp vụ kho:** Tự động trừ tồn kho khi mua hàng thành công và tự động hoàn trả số lượng vào kho khi hủy đơn.

---

## 🛠️ XỬ LÝ LỖI THƯỜNG GẶP (FAQ)

1. **Lỗi `Communications link failure` hoặc `Connection refused`:**
   - **Nguyên nhân:** Chưa bật MySQL trong XAMPP hoặc sai cổng kết nối.
   - **Cách sửa:** Kiểm tra xem XAMPP đã Start MySQL chưa. Xem cổng trong XAMPP là `3306` hay `3307` để sửa lại file `application.properties`.

2. **Lỗi `Access denied for user 'root'@'localhost'`:**
   - **Nguyên nhân:** Tài khoản root MySQL của bạn có mật khẩu nhưng trong `application.properties` đang để trống.
   - **Cách sửa:** Điền đúng mật khẩu MySQL của bạn vào dòng `spring.datasource.password=...`.

3. **Lỗi `Web server failed to start. Port 8080 was already in use`:**
   - **Nguyên nhân:** Cổng `8080` đang bị ứng dụng khác trên máy chiếm dụng.
   - **Cách sửa:** Sửa dòng `server.port=8080` thành `server.port=8081` trong `application.properties`, sau đó truy cập web qua `http://localhost:8081`.
