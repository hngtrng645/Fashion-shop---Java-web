package com.fashionshop.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class Order {
    private Long id;
    private Long userId;
    private String userFullName;
    private BigDecimal totalAmount;
    private String voucherCode;
    private BigDecimal discountAmount = BigDecimal.ZERO;
    private String paymentMethod;
    private String paymentStatus;
    private String paymentRef;
    private LocalDateTime paidAt;
    private String status;
    private String shippingAddress;
    private String phone;
    private String note;
    private LocalDateTime createdAt;
    private List<OrderDetail> details;

    public Order() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getUserFullName() { return userFullName; }
    public void setUserFullName(String userFullName) { this.userFullName = userFullName; }

    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }

    public String getVoucherCode() { return voucherCode; }
    public void setVoucherCode(String voucherCode) { this.voucherCode = voucherCode; }

    public BigDecimal getDiscountAmount() {
        return discountAmount != null ? discountAmount : BigDecimal.ZERO;
    }
    public void setDiscountAmount(BigDecimal discountAmount) {
        this.discountAmount = discountAmount != null ? discountAmount : BigDecimal.ZERO;
    }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }

    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }

    public String getPaymentRef() { return paymentRef; }
    public void setPaymentRef(String paymentRef) { this.paymentRef = paymentRef; }

    public LocalDateTime getPaidAt() { return paidAt; }
    public void setPaidAt(LocalDateTime paidAt) { this.paidAt = paidAt; }

    public boolean isPaid() {
        return "PAID".equalsIgnoreCase(paymentStatus);
    }

    public boolean isCancellableByUser() {
        return "PENDING".equalsIgnoreCase(status);
    }

    public String getPaymentMethodText() {
        if ("BANK_TRANSFER".equalsIgnoreCase(paymentMethod)) {
            return "Chuyển khoản ngân hàng / Quét mã QR";
        }
        return "Thanh toán khi nhận hàng (COD)";
    }

    public String getPaymentStatusText() {
        if ("PAID".equalsIgnoreCase(paymentStatus)) {
            return "Đã thanh toán";
        }
        if ("FAILED".equalsIgnoreCase(paymentStatus)) {
            return "Thanh toán thất bại";
        }
        return "Chờ xác nhận thanh toán";
    }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public static List<String> allowedNextStatuses(String status) {
        if (status == null) return List.of();
        return switch (status) {
            case "PENDING" -> List.of("CONFIRMED", "CANCELLED");
            case "CONFIRMED" -> List.of("SHIPPING", "CANCELLED");
            case "SHIPPING" -> List.of("COMPLETED");
            default -> List.of();
        };
    }

    public List<String> getNextStatuses() {
        return allowedNextStatuses(status);
    }

    public String getShippingAddress() { return shippingAddress; }
    public void setShippingAddress(String shippingAddress) { this.shippingAddress = shippingAddress; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public List<OrderDetail> getDetails() { return details; }
    public void setDetails(List<OrderDetail> details) { this.details = details; }

    public String getStatusText() {
        if (status == null) return "Chờ xác nhận";
        return switch (status) {
            case "PENDING" -> "Chờ xác nhận";
            case "CONFIRMED" -> "Đã xác nhận";
            case "SHIPPING" -> "Giao hàng";
            case "COMPLETED" -> "Đã giao hàng";
            case "CANCELLED" -> "Đã hủy";
            default -> status;
        };
    }
}