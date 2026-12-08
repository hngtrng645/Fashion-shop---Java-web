package com.fashionshop.controller;

import com.fashionshop.model.User;
import com.fashionshop.service.CartService;
import com.fashionshop.service.OrderService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class OrderController {

    private final OrderService orderService;
    private final CartService cartService;

    public OrderController(OrderService orderService, CartService cartService) {
        this.orderService = orderService;
        this.cartService = cartService;
    }

    private User getUser(HttpSession session) {
        return (User) session.getAttribute("currentUser");
    }

    @GetMapping("/checkout")
    public String checkout(Model model, HttpSession session) {
        User user = getUser(session);
        if (user == null) return "redirect:/login";

        var items = cartService.getCartItems(user.getId());
        if (items.isEmpty()) return "redirect:/cart";

        model.addAttribute("cartItems", items);
        model.addAttribute("total", cartService.getTotal(user.getId()));
        model.addAttribute("currentUser", user);
        return "cart/checkout";
    }

    @PostMapping("/checkout")
    public String placeOrder(@RequestParam String shippingAddress,
                             @RequestParam String phone,
                             @RequestParam(required = false) String note,
                             @RequestParam(defaultValue = "COD") String paymentMethod,
                             @RequestParam(required = false) String voucherCode,
                             HttpSession session,
                             RedirectAttributes ra) {
        User user = getUser(session);
        if (user == null) return "redirect:/login";

        Long orderId = orderService.placeOrder(user.getId(), shippingAddress, phone, note, paymentMethod, voucherCode);
        if (orderId != null) {
            ra.addFlashAttribute("success", "Đặt hàng thành công! Mã đơn: #" + orderId);
            return "redirect:/orders/" + orderId;
        }
        ra.addFlashAttribute("error", "Đặt hàng thất bại! Vui lòng kiểm tra sản phẩm còn bán và số lượng tồn kho trong giỏ hàng.");
        return "redirect:/checkout";
    }

    @PostMapping("/orders/{id}/confirm-transfer")
    public String confirmTransfer(@PathVariable Long id,
                                  @RequestParam(required = false) String paymentRef,
                                  HttpSession session,
                                  RedirectAttributes ra) {
        User user = getUser(session);
        if (user == null) return "redirect:/login";

        var order = orderService.getOrderById(id);
        if (order == null || !order.getUserId().equals(user.getId())) {
            return "redirect:/orders";
        }

        if ("BANK_TRANSFER".equalsIgnoreCase(order.getPaymentMethod()) && !"PAID".equalsIgnoreCase(order.getPaymentStatus())) {
            boolean ok = orderService.markAsPaid(id, paymentRef);
            ra.addFlashAttribute(ok ? "success" : "error",
                    ok ? "Đã ghi nhận xác nhận thanh toán chuyển khoản cho đơn #" + id : "Không thể cập nhật trạng thái thanh toán.");
        }
        return "redirect:/orders/" + id;
    }

    @PostMapping("/orders/{id}/cancel")
    public String cancelOrder(@PathVariable Long id, HttpSession session, RedirectAttributes ra) {
        User user = getUser(session);
        if (user == null) return "redirect:/login";

        boolean ok = orderService.cancelOrderByUser(id, user.getId());
        ra.addFlashAttribute(ok ? "success" : "error",
                ok ? "Đã hủy đơn hàng #" + id + " và hoàn lại tồn kho." : "Không thể hủy đơn hàng này.");
        return "redirect:/orders/" + id;
    }

    @GetMapping("/orders")
    public String myOrders(Model model, HttpSession session) {
        User user = getUser(session);
        if (user == null) return "redirect:/login";

        model.addAttribute("orders", orderService.getOrdersByUser(user.getId()));
        model.addAttribute("currentUser", user);
        return "order/orders";
    }

    @GetMapping("/orders/{id}")
    public String orderDetail(@PathVariable Long id, Model model, HttpSession session) {
        User user = getUser(session);
        if (user == null) return "redirect:/login";

        var order = orderService.getOrderById(id);
        if (order == null || !order.getUserId().equals(user.getId())) {
            return "redirect:/orders";
        }
        model.addAttribute("order", order);
        model.addAttribute("currentUser", user);
        return "order/order-detail";
    }
    @GetMapping("/api/vouchers/check")
    @ResponseBody
    public java.util.Map<String, Object> checkVoucher(@RequestParam(required = false) String code, HttpSession session) {
        User user = getUser(session);
        if (user == null) {
            return java.util.Map.of("valid", false, "message", "Vui lòng đăng nhập");
        }
        java.math.BigDecimal subtotal = cartService.getTotal(user.getId());
        java.math.BigDecimal discount = orderService.previewVoucherDiscount(code, subtotal);
        java.math.BigDecimal finalTotal = subtotal.subtract(discount).max(java.math.BigDecimal.ZERO);
        boolean valid = discount.compareTo(java.math.BigDecimal.ZERO) > 0;
        return java.util.Map.of(
                "valid", valid,
                "discount", discount,
                "finalTotal", finalTotal,
                "message", valid ? "Áp dụng mã thành công!" : "Mã không hợp lệ hoặc đơn chưa đạt giá trị tối thiểu."
        );
    }
}