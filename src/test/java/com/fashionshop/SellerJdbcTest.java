package com.fashionshop;

import com.fashionshop.dao.impl.*;
import com.fashionshop.model.Product;
import com.fashionshop.service.impl.*;
import com.fashionshop.util.DBConnection;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.*;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** JDBC thật trên H2 ở MySQL mode, không đụng database của người dùng. */
class SellerJdbcTest {
    private String url;
    private ProductDAOImpl products;
    private OrderDAOImpl orders;
    private CartDAOImpl cart;

    @BeforeEach
    void setUp() throws Exception {
        url = "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=5000";
        DBConnection db = mock(DBConnection.class);
        when(db.getConnection()).thenAnswer(invocation -> DriverManager.getConnection(url));
        products = new ProductDAOImpl(db);
        orders = new OrderDAOImpl(db);
        cart = new CartDAOImpl(db);
        execute("CREATE TABLE users (id BIGINT PRIMARY KEY, full_name VARCHAR(100))");
        execute("CREATE TABLE categories (id BIGINT PRIMARY KEY, name VARCHAR(100))");
        execute("CREATE TABLE products (id BIGINT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(200), description TEXT, price DECIMAL(15,2), quantity INT, image VARCHAR(500), category_id BIGINT, status INT DEFAULT 1)");
        execute("CREATE TABLE orders (id BIGINT AUTO_INCREMENT PRIMARY KEY, user_id BIGINT, total_amount DECIMAL(15,2), status VARCHAR(30), shipping_address TEXT, phone VARCHAR(20), note TEXT, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
        execute("CREATE TABLE order_details (id BIGINT AUTO_INCREMENT PRIMARY KEY, order_id BIGINT, product_id BIGINT, product_name VARCHAR(200), price DECIMAL(15,2), quantity INT, FOREIGN KEY(product_id) REFERENCES products(id))");
        execute("CREATE TABLE cart_items (id BIGINT AUTO_INCREMENT PRIMARY KEY, user_id BIGINT, product_id BIGINT, quantity INT)");
        execute("INSERT INTO users VALUES (3, 'Khách hàng')");
        execute("INSERT INTO categories VALUES (1, 'Áo thun')");
        execute("INSERT INTO products (id, name, description, price, quantity, category_id, status) VALUES (1, 'Áo thử nghiệm', '', 10, 8, 1, 1)");
        execute("INSERT INTO orders (id, user_id, total_amount, status) VALUES (7, 3, 20, 'PENDING')");
        execute("INSERT INTO order_details (order_id, product_id, product_name, price, quantity) VALUES (7, 1, 'Áo thử nghiệm', 10, 2)");
        execute("ALTER TABLE orders ADD COLUMN voucher_code VARCHAR(50)");
        execute("ALTER TABLE orders ADD COLUMN discount_amount DECIMAL(15,2) DEFAULT 0");
        execute("ALTER TABLE orders ADD COLUMN payment_method VARCHAR(30)");
        execute("ALTER TABLE orders ADD COLUMN payment_status VARCHAR(30)");
        execute("ALTER TABLE orders ADD COLUMN payment_ref VARCHAR(100)");
        execute("ALTER TABLE orders ADD COLUMN paid_at TIMESTAMP");
    }

    @Test
    void cancellationRestocksExactlyOnceAndPreservesOrderHistory() throws Exception {
        assertTrue(orders.updateStatus(7L, "CANCELLED"));
        assertEquals(10, scalar("SELECT quantity FROM products WHERE id = 1"));
        assertFalse(orders.updateStatus(7L, "CANCELLED"));
        assertFalse(orders.updateStatus(7L, "PENDING"));
        assertEquals(10, scalar("SELECT quantity FROM products WHERE id = 1"));
        assertEquals("CANCELLED", orders.findById(7L).getStatus());
        assertEquals(1, orders.findById(7L).getDetails().size());
    }

    @Test
    void concurrentCancellationCannotDoubleRestock() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Callable<Boolean> cancel = () -> { start.await(); return orders.updateStatus(7L, "CANCELLED"); };
            Future<Boolean> first = pool.submit(cancel);
            Future<Boolean> second = pool.submit(cancel);
            start.countDown();
            assertNotEquals(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS));
            assertEquals(10, scalar("SELECT quantity FROM products WHERE id = 1"));
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void failedStatusWriteRollsBackStockRestoration() throws Exception {
        execute("ALTER TABLE orders ADD CONSTRAINT reject_cancel CHECK (status <> 'CANCELLED')");
        assertFalse(orders.updateStatus(7L, "CANCELLED"));
        assertEquals(8, scalar("SELECT quantity FROM products WHERE id = 1"));
        assertEquals("PENDING", orders.findById(7L).getStatus());
    }

    @Test
    void stoppingSalesPreservesProductCartAndHistoricalDetailsAndAllowsReactivation() throws Exception {
        execute("INSERT INTO cart_items (user_id, product_id, quantity) VALUES (3, 1, 1)");
        ProductServiceImpl service = new ProductServiceImpl(products);
        assertTrue(service.deleteProduct(1L));
        assertEquals(0, products.findById(1L).getStatus());
        assertTrue(service.getAllProducts().isEmpty());
        assertEquals(1, service.getManagedProducts().size());
        assertTrue(products.search("Áo").isEmpty());
        assertTrue(products.findByCategory(1L).isEmpty());
        assertEquals(1, orders.findById(7L).getDetails().size());
        assertEquals(1, scalar("SELECT COUNT(*) FROM cart_items"));
        Product product = products.findById(1L);
        product.setStatus(1);
        assertTrue(service.updateProduct(product));
        assertEquals(1, service.getAllProducts().size());
    }

    @Test
    void purchaseThenSellerCancellationReturnsStockToOriginalValue() throws Exception {
        execute("INSERT INTO cart_items (user_id, product_id, quantity) VALUES (3, 1, 2)");
        OrderServiceImpl service = new OrderServiceImpl(orders, cart, products);
        Long id = service.placeOrder(3L, "Hà Nội", "0901234567", "Giao giờ hành chính");
        assertNotNull(id);
        assertEquals(6, scalar("SELECT quantity FROM products WHERE id = 1"));
        assertTrue(cart.findByUserId(3L).isEmpty());
        assertEquals(1, orders.findById(id).getDetails().size());
        assertTrue(service.updateStatus(id, "CONFIRMED"));
        assertTrue(service.updateStatus(id, "CANCELLED"));
        assertEquals(8, scalar("SELECT quantity FROM products WHERE id = 1"));
        assertFalse(service.updateStatus(id, "CANCELLED"));
        assertEquals(8, scalar("SELECT quantity FROM products WHERE id = 1"));
    }

    @Test
    void completedOrderCannotBeCancelledOrReopened() throws Exception {
        assertFalse(orders.updateStatus(7L, "COMPLETED"));
        assertTrue(orders.updateStatus(7L, "CONFIRMED"));
        assertTrue(orders.updateStatus(7L, "SHIPPING"));
        assertFalse(orders.updateStatus(7L, "CANCELLED"));
        assertTrue(orders.updateStatus(7L, "COMPLETED"));
        assertFalse(orders.updateStatus(7L, "CANCELLED"));
        assertEquals(8, scalar("SELECT quantity FROM products WHERE id = 1"));
    }

    private void execute(String sql) throws SQLException {
        try (Connection conn = DriverManager.getConnection(url); Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        }
    }

    private int scalar(String sql) throws SQLException {
        try (Connection conn = DriverManager.getConnection(url); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            assertTrue(rs.next());
            return rs.getInt(1);
        }
    }
}
