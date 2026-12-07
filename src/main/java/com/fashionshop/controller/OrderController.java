@PostMapping("/checkout")
public String placeOrder(@RequestParam String shippingAddress,
                         @RequestParam String phone,
                         @RequestParam(required = false) String note,
                         @RequestParam(defaultValue = "COD") String paymentMethod,
                         HttpSession session,
                         RedirectAttributes ra) {
    User user = getUser(session);
    if (user == null) return "redirect:/login";

    Long orderId = orderService.placeOrder(user.getId(), shippingAddress, phone, note, paymentMethod);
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