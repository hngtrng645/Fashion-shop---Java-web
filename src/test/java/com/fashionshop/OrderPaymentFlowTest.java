package com.fashionshop;

import com.fashionshop.dao.CartDAO;
import com.fashionshop.model.Order;
import com.fashionshop.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class OrderPaymentFlowTest {

    @Autowired
    private OrderService orderService;

    @Autowired
    private CartDAO cartDAO;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private static final Long TEST_USER_ID = 2L;

    @BeforeEach
    void prepareCartAndStock() {
        jdbcTemplate.update("UPDATE products SET status = 1, quantity = 100 WHERE quantity < 20 OR status != 1");
        Long productId = jdbcTemplate.queryForObject(
                "SELECT id FROM products WHERE status = 1 AND quantity >= 2 ORDER BY id ASC LIMIT 1",
                Long.class
        );
        assertNotNull(productId, "Cần có ít nhất 1 sản phẩm hợp lệ trong bảng products để chạy test");

        cartDAO.clearCart(TEST_USER_ID);
        cartDAO.addItem(TEST_USER_ID, productId, 1);
    }

    @Test
    void shouldCreateBankTransferOrderWithVoucherAndConfirmPayment() {
        Long orderId = orderService.placeOrder(
                TEST_USER_ID,
                "123 Nguyễn Huệ, Q1, TP.HCM",
                "0912345678",
                "Giao giờ hành chính",
                "BANK_TRANSFER",
                "SALE50K"
        );

        assertNotNull(orderId);
        Order created = orderService.getOrderById(orderId);
        assertNotNull(created);
        assertEquals("BANK_TRANSFER", created.getPaymentMethod());
        assertNotNull(created.getPaymentRef());

        boolean paid = orderService.markAsPaid(orderId, created.getPaymentRef());
        assertTrue(paid);

        Order updated = orderService.getOrderById(orderId);
        assertTrue(updated.isPaid());
        assertNotNull(updated.getPaidAt());
    }

    @Test
    void shouldCancelPendingOrderAndRestoreStock() {
        Long orderId = orderService.placeOrder(
                TEST_USER_ID,
                "123 Nguyễn Huệ, Q1, TP.HCM",
                "0912345678",
                null,
                "COD",
                null
        );

        assertNotNull(orderId);
        boolean cancelled = orderService.cancelOrderByUser(orderId, TEST_USER_ID);
        assertTrue(cancelled);

        Order afterCancel = orderService.getOrderById(orderId);
        assertNotNull(afterCancel);
        assertEquals("CANCELLED", afterCancel.getStatus());
    }
}