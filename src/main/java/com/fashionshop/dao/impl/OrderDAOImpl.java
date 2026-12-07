@Override
public Long createOrder(Order order) {
    String sql = "INSERT INTO orders (user_id, total_amount, payment_method, payment_status, payment_ref, paid_at, status, shipping_address, phone, note) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
    try (Connection conn = dbConnection.getConnection();
         PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
        String method = order.getPaymentMethod() != null ? order.getPaymentMethod() : "COD";
        String payStatus = order.getPaymentStatus() != null ? order.getPaymentStatus() : "UNPAID";

        ps.setLong(1, order.getUserId());
        ps.setBigDecimal(2, order.getTotalAmount());
        ps.setString(3, method);
        ps.setString(4, payStatus);
        ps.setString(5, order.getPaymentRef());
        ps.setTimestamp(6, order.getPaidAt() != null ? Timestamp.valueOf(order.getPaidAt()) : null);
        ps.setString(7, order.getStatus() != null ? order.getStatus() : "PENDING");
        ps.setString(8, order.getShippingAddress());
        ps.setString(9, order.getPhone());
        ps.setString(10, order.getNote());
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

private Order mapOrder(ResultSet rs) throws SQLException {
    Order o = new Order();
    o.setId(rs.getLong("id"));
    o.setUserId(rs.getLong("user_id"));
    o.setTotalAmount(rs.getBigDecimal("total_amount"));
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