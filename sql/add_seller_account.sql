-- Chạy một lần trên database hiện có; KHÔNG import lại fashion_shop.sql vì file đó xóa bảng.
-- Không thay đổi tài khoản đã tồn tại và không xóa đơn hàng/sản phẩm.
USE fashion_shop;

INSERT INTO users (username, password, full_name, email, phone, address, role)
SELECT 'seller', '123456', 'Người bán Fashion Shop', 'seller@fashionshop.com', '0908888888', 'Hà Nội', 'SELLER'
WHERE NOT EXISTS (SELECT 1 FROM users WHERE username = 'seller');

-- Nếu username 'seller' đã thuộc một tài khoản khác, Admin có thể cấp quyền SELLER
-- cho tài khoản phù hợp tại /admin/users thay vì ghi đè dữ liệu hiện có.
