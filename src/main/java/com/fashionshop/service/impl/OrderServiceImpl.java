@Override
public Long placeOrder(Long userId, String shippingAddress, String phone, String note, String paymentMethod) {
    List<CartItem> cartItems = cartDAO.findByUserId(userId);
    if (cartItems.isEmpty()) return null;
    for (CartItem item : cartItems) {
        Product product = productDAO.findById(item.getProductId());
        if (product == null || !Integer.valueOf(1).equals(product.getStatus())
                || item.getQuantity() <= 0 || item.getQuantity() > product.getQuantity()) return null;
    }

    BigDecimal total = cartItems.stream()
            .map(CartItem::getSubTotal)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

    String normalizedMethod = "BANK_TRANSFER".equalsIgnoreCase(paymentMethod) ? "BANK_TRANSFER" : "COD";
    String paymentStatus = "BANK_TRANSFER".equals(normalizedMethod) ? "PENDING_PAYMENT" : "UNPAID";
    String paymentRef = "BANK_TRANSFER".equals(normalizedMethod)
            ? "FS" + System.currentTimeMillis()
            : null;

    Order order = new Order();
    order.setUserId(userId);
    order.setTotalAmount(total);
    order.setPaymentMethod(normalizedMethod);
    order.setPaymentStatus(paymentStatus);
    order.setPaymentRef(paymentRef);
    order.setStatus("PENDING");
    order.setShippingAddress(shippingAddress);
    order.setPhone(phone);
    order.setNote(note);

    Long orderId = orderDAO.createOrder(order);
    if (orderId == null) return null;

    for (CartItem item : cartItems) {
        OrderDetail detail = new OrderDetail();
        detail.setOrderId(orderId);
        detail.setProductId(item.getProductId());
        detail.setProductName(item.getProduct().getName());
        detail.setPrice(item.getProduct().getPrice());
        detail.setQuantity(item.getQuantity());
        orderDAO.createOrderDetail(detail);

        productDAO.reduceStock(item.getProductId(), item.getQuantity());
    }

    cartDAO.clearCart(userId);
    return orderId;
}

@Override
public Long placeOrder(Long userId, String shippingAddress, String phone, String note) {
    return placeOrder(userId, shippingAddress, phone, note, "COD");
}

@Override
public boolean markAsPaid(Long orderId, String paymentRef) {
    return orderDAO.markAsPaid(orderId, paymentRef);
}