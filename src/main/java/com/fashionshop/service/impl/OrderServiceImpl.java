package com.fashionshop.service.impl;

import com.fashionshop.dao.CartDAO;
import com.fashionshop.dao.OrderDAO;
import com.fashionshop.dao.ProductDAO;
import com.fashionshop.model.*;
import com.fashionshop.service.OrderService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class OrderServiceImpl implements OrderService {

    private final OrderDAO orderDAO;
    private final CartDAO cartDAO;
    private final ProductDAO productDAO;

    public OrderServiceImpl(OrderDAO orderDAO, CartDAO cartDAO, ProductDAO productDAO) {
        this.orderDAO = orderDAO;
        this.cartDAO = cartDAO;
        this.productDAO = productDAO;
    }

    @Override
    public Long placeOrder(Long userId, String shippingAddress, String phone, String note,
                           String paymentMethod, String voucherCode) {
        List<CartItem> cartItems = cartDAO.findByUserId(userId);
        if (cartItems.isEmpty()) return null;
        for (CartItem item : cartItems) {
            Product product = productDAO.findById(item.getProductId());
            if (product == null || !Integer.valueOf(1).equals(product.getStatus())
                    || item.getQuantity() <= 0 || item.getQuantity() > product.getQuantity()) {
                return null;
            }
        }

        BigDecimal subtotal = cartItems.stream()
                .map(CartItem::getSubTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal discount = orderDAO.calculateAndApplyVoucher(voucherCode, subtotal);
        BigDecimal finalTotal = subtotal.subtract(discount).max(BigDecimal.ZERO);

        String normalizedMethod = "BANK_TRANSFER".equalsIgnoreCase(paymentMethod) ? "BANK_TRANSFER" : "COD";
        String paymentStatus = "BANK_TRANSFER".equals(normalizedMethod) ? "PENDING_PAYMENT" : "UNPAID";
        String paymentRef = "BANK_TRANSFER".equals(normalizedMethod)
                ? "FS" + System.currentTimeMillis()
                : null;

        Order order = new Order();
        order.setUserId(userId);
        order.setVoucherCode(discount.compareTo(BigDecimal.ZERO) > 0 && voucherCode != null
                ? voucherCode.trim().toUpperCase() : null);
        order.setDiscountAmount(discount);
        order.setTotalAmount(finalTotal);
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
        return placeOrder(userId, shippingAddress, phone, note, "COD", null);
    }

    @Override
    public boolean markAsPaid(Long orderId, String paymentRef) {
        return orderDAO.markAsPaid(orderId, paymentRef);
    }

    @Override
    public boolean cancelOrderByUser(Long orderId, Long userId) {
        Order order = orderDAO.findById(orderId);
        if (order == null || !order.getUserId().equals(userId) || !order.isCancellableByUser()) {
            return false;
        }
        return updateStatus(orderId, "CANCELLED");
    }

    @Override
    public List<Order> getOrdersByUser(Long userId) {
        return orderDAO.findByUserId(userId);
    }

    @Override
    public List<Order> getAllOrders() {
        return orderDAO.findAll();
    }

    @Override
    public Order getOrderById(Long id) {
        return orderDAO.findById(id);
    }

    @Override
    public boolean updateStatus(Long orderId, String status) {
        Order order = orderDAO.findById(orderId);
        if (order == null || !order.getNextStatuses().contains(status)) return false;
        return orderDAO.updateStatus(orderId, status);
    }
    @Override
    public BigDecimal previewVoucherDiscount(String voucherCode, BigDecimal subtotal) {
        return orderDAO.previewVoucherDiscount(voucherCode, subtotal);
    }
}