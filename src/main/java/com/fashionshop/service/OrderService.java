package com.fashionshop.service;

import com.fashionshop.model.Order;

import java.util.List;

public interface OrderService {
    Long placeOrder(Long userId, String shippingAddress, String phone, String note,
                    String paymentMethod, String voucherCode);
    Long placeOrder(Long userId, String shippingAddress, String phone, String note);
    boolean markAsPaid(Long orderId, String paymentRef);
    boolean cancelOrderByUser(Long orderId, Long userId);
    List<Order> getOrdersByUser(Long userId);
    List<Order> getAllOrders();
    Order getOrderById(Long id);
    boolean updateStatus(Long orderId, String status);
    java.math.BigDecimal previewVoucherDiscount(String voucherCode, java.math.BigDecimal subtotal);
}