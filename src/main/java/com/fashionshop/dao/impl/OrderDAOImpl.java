package com.fashionshop.dao.impl;

import com.fashionshop.dao.OrderDAO;
import com.fashionshop.model.Order;
import com.fashionshop.model.OrderDetail;
import com.fashionshop.util.DBConnection;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@Repository
public class OrderDAOImpl implements OrderDAO {

    private final DBConnection dbConnection;

    public OrderDAOImpl(DBConnection dbConnection) {
        this.dbConnection = dbConnection;
    }

    @Override
    public Long createOrder(Order order) {
        String sql = "INSERT INTO orders (user_id, total_amount, voucher_code, discount_amount, payment_method, payment_status, payment_ref, paid_at, status, shipping_address, phone, note) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            String method = order.getPaymentMethod() != null ? order.getPaymentMethod() : "COD";
            String payStatus = order.getPaymentStatus() != null ? order.getPaymentStatus() : "UNPAID";

            ps.setLong(1, order.getUserId());
            ps.setBigDecimal(2, order.getTotalAmount());
            ps.setString(3, order.getVoucherCode());
            ps.setBigDecimal(4, order.getDiscountAmount());
            ps.setString(5, method);
            ps.setString(6, payStatus);
            ps.setString(7, order.getPaymentRef());
            ps.setTimestamp(8, order.getPaidAt() != null ? Timestamp.valueOf(order.getPaidAt()) : null);
            ps.setString(9, order.getStatus() != null ? order.getStatus() : "PENDING");
            ps.setString(10, order.getShippingAddress());
            ps.setString(11, order.getPhone());
            ps.setString(12, order.getNote());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getLong(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public boolean markAsPaid(Long orderId, String paymentRef) {
        String sql = "UPDATE orders SET payment_status = 'PAID', payment_ref = COALESCE(?, payment_ref), paid_at = CURRENT_TIMESTAMP WHERE id = ?";
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, paymentRef);
            ps.setLong(2, orderId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public BigDecimal calculateAndApplyVoucher(String voucherCode, BigDecimal subtotal) {
        if (voucherCode == null || voucherCode.isBlank() || subtotal == null || subtotal.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        String selectSql = "SELECT discount_amount, min_order_amount, remaining_qty FROM vouchers " +
                "WHERE UPPER(code) = UPPER(?) AND active = 1";
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(selectSql)) {
            ps.setString(1, voucherCode.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return BigDecimal.ZERO;
                BigDecimal minOrder = rs.getBigDecimal("min_order_amount");
                int remaining = rs.getInt("remaining_qty");
                if (remaining <= 0 || subtotal.compareTo(minOrder) < 0) {
                    return BigDecimal.ZERO;
                }
                BigDecimal discount = rs.getBigDecimal("discount_amount");
                if (discount.compareTo(subtotal) > 0) {
                    discount = subtotal;
                }
                try (PreparedStatement upd = conn.prepareStatement(
                        "UPDATE vouchers SET remaining_qty = remaining_qty - 1 WHERE UPPER(code) = UPPER(?) AND remaining_qty > 0")) {
                    upd.setString(1, voucherCode.trim());
                    upd.executeUpdate();
                }
                return discount;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return BigDecimal.ZERO;
        }
    }

    @Override
    public boolean createOrderDetail(OrderDetail detail) {
        String sql = "INSERT INTO order_details (order_id, product_id, product_name, price, quantity) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, detail.getOrderId());
            ps.setLong(2, detail.getProductId());
            ps.setString(3, detail.getProductName());
            ps.setBigDecimal(4, detail.getPrice());
            ps.setInt(5, detail.getQuantity());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public List<Order> findByUserId(Long userId) {
        List<Order> list = new ArrayList<>();
        String sql = "SELECT * FROM orders WHERE user_id = ? ORDER BY created_at DESC";
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapOrder(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public List<Order> findAll() {
        List<Order> list = new ArrayList<>();
        String sql = "SELECT o.*, u.full_name FROM orders o JOIN users u ON o.user_id = u.id ORDER BY o.created_at DESC";
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Order order = mapOrder(rs);
                order.setUserFullName(rs.getString("full_name"));
                list.add(order);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public Order findById(Long id) {
        String sql = "SELECT o.*, u.full_name FROM orders o JOIN users u ON o.user_id = u.id WHERE o.id = ?";
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Order order = mapOrder(rs);
                    order.setUserFullName(rs.getString("full_name"));
                    order.setDetails(findDetailsByOrderId(id));
                    return order;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public boolean updateStatus(Long orderId, String status) {
        try (Connection conn = dbConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement lock = conn.prepareStatement("SELECT status FROM orders WHERE id = ? FOR UPDATE")) {
                    lock.setLong(1, orderId);
                    try (ResultSet rs = lock.executeQuery()) {
                        if (!rs.next() || !Order.allowedNextStatuses(rs.getString("status")).contains(status)) {
                            conn.rollback();
                            return false;
                        }
                    }
                }
                if ("CANCELLED".equals(status)) {
                    try (PreparedStatement details = conn.prepareStatement(
                            "SELECT product_id, quantity FROM order_details WHERE order_id = ?");
                         PreparedStatement stock = conn.prepareStatement(
                                 "UPDATE products SET quantity = quantity + ? WHERE id = ?")) {
                        details.setLong(1, orderId);
                        try (ResultSet rs = details.executeQuery()) {
                            while (rs.next()) {
                                stock.setInt(1, rs.getInt("quantity"));
                                stock.setLong(2, rs.getLong("product_id"));
                                if (stock.executeUpdate() != 1) throw new SQLException("Không thể hoàn tồn kho");
                            }
                        }
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement("UPDATE orders SET status = ? WHERE id = ?")) {
                    ps.setString(1, status);
                    ps.setLong(2, orderId);
                    if (ps.executeUpdate() != 1) throw new SQLException("Không thể cập nhật đơn hàng");
                }
                conn.commit();
                return true;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public List<OrderDetail> findDetailsByOrderId(Long orderId) {
        List<OrderDetail> list = new ArrayList<>();
        String sql = "SELECT * FROM order_details WHERE order_id = ?";
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    OrderDetail d = new OrderDetail();
                    d.setId(rs.getLong("id"));
                    d.setOrderId(rs.getLong("order_id"));
                    d.setProductId(rs.getLong("product_id"));
                    d.setProductName(rs.getString("product_name"));
                    d.setPrice(rs.getBigDecimal("price"));
                    d.setQuantity(rs.getInt("quantity"));
                    list.add(d);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }
    @Override
    public BigDecimal previewVoucherDiscount(String voucherCode, BigDecimal subtotal) {
        if (voucherCode == null || voucherCode.isBlank() || subtotal == null || subtotal.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        String sql = "SELECT discount_amount, min_order_amount, remaining_qty FROM vouchers " +
                "WHERE UPPER(code) = UPPER(?) AND active = 1";
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, voucherCode.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return BigDecimal.ZERO;
                BigDecimal minOrder = rs.getBigDecimal("min_order_amount");
                int remaining = rs.getInt("remaining_qty");
                if (remaining <= 0 || subtotal.compareTo(minOrder) < 0) {
                    return BigDecimal.ZERO;
                }
                BigDecimal discount = rs.getBigDecimal("discount_amount");
                return discount.compareTo(subtotal) > 0 ? subtotal : discount;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return BigDecimal.ZERO;
        }
    }

    private Order mapOrder(ResultSet rs) throws SQLException {
        Order o = new Order();
        o.setId(rs.getLong("id"));
        o.setUserId(rs.getLong("user_id"));
        o.setTotalAmount(rs.getBigDecimal("total_amount"));
        o.setVoucherCode(rs.getString("voucher_code"));
        BigDecimal disc = rs.getBigDecimal("discount_amount");
        o.setDiscountAmount(disc != null ? disc : BigDecimal.ZERO);
        o.setPaymentMethod(rs.getString("payment_method"));
        o.setPaymentStatus(rs.getString("payment_status"));
        o.setPaymentRef(rs.getString("payment_ref"));
        Timestamp paidTs = rs.getTimestamp("paid_at");
        if (paidTs != null) o.setPaidAt(paidTs.toLocalDateTime());
        o.setStatus(rs.getString("status"));
        o.setShippingAddress(rs.getString("shipping_address"));
        o.setPhone(rs.getString("phone"));
        o.setNote(rs.getString("note"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) o.setCreatedAt(ts.toLocalDateTime());
        return o;
    }
    private void insertInventoryLog(Connection conn, Long orderId, Long productId,
                                    String actionType, int quantityDelta, String note) throws SQLException {
        String sql = "INSERT INTO inventory_logs (order_id, product_id, action_type, quantity_delta, note) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (orderId != null) ps.setLong(1, orderId); else ps.setNull(1, Types.BIGINT);
            if (productId != null) ps.setLong(2, productId); else ps.setNull(2, Types.BIGINT);
            ps.setString(3, actionType);
            ps.setInt(4, quantityDelta);
            ps.setString(5, note);
            ps.executeUpdate();
        }
    }

}