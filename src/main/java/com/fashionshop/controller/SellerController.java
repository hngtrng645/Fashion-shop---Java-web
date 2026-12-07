package com.fashionshop.controller;

import com.fashionshop.model.Order;
import com.fashionshop.model.Category;
import com.fashionshop.model.Product;
import com.fashionshop.service.ProductService;
import com.fashionshop.service.CategoryService;
import com.fashionshop.service.OrderService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;

@Controller
@RequestMapping("/seller")
public class SellerController {

    private final ProductService productService;
    private final CategoryService categoryService;
    private final OrderService orderService;

    public SellerController(ProductService productService,
                           CategoryService categoryService,
                           OrderService orderService) {
        this.productService = productService;
        this.categoryService = categoryService;
        this.orderService = orderService;
    }

    @GetMapping({"", "/"})
    public String index() {
        return "redirect:/seller/dashboard";
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model, HttpSession session) {
        List<Order> orders = orderService.getAllOrders();
        BigDecimal totalRevenue = orders.stream()
                .filter(o -> "COMPLETED".equals(o.getStatus()))
                .map(Order::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<Product> products = productService.getManagedProducts();
        model.addAttribute("productCount", products.size());
        model.addAttribute("pendingCount", orders.stream().filter(o -> "PENDING".equals(o.getStatus())).count());
        model.addAttribute("orderCount", orders.size());
        model.addAttribute("totalRevenue", totalRevenue);
        model.addAttribute("lowStockProducts", products.stream()
                .filter(p -> Integer.valueOf(1).equals(p.getStatus()) && p.getQuantity() <= 5).toList());
        model.addAttribute("recentOrders", orders.stream().limit(5).toList());
        model.addAttribute("currentUser", session.getAttribute("currentUser"));
        return "seller/dashboard";
    }

    @GetMapping("/categories")
    public String categories(Model model, HttpSession session) {
        model.addAttribute("categories", categoryService.getAllCategories());
        model.addAttribute("currentUser", session.getAttribute("currentUser"));
        return "seller/categories";
    }

    @PostMapping("/categories/save")
    public String saveCategory(@RequestParam(required = false) Long id, @RequestParam String name,
                               @RequestParam(defaultValue = "") String description,
                               @RequestParam(defaultValue = "") String image, RedirectAttributes ra) {
        Category category = new Category();
        category.setId(id);
        category.setName(name);
        category.setDescription(description);
        category.setImage(image);
        boolean success = categoryService.saveCategory(category);
        ra.addFlashAttribute(success ? "success" : "error", success ? "Đã lưu danh mục." : "Không thể lưu danh mục. Kiểm tra tên (1–100 ký tự) và link ảnh.");
        return "redirect:/seller/categories";
    }

    @GetMapping("/orders")
    public String manageOrders(@RequestParam(required = false) String status, Model model, HttpSession session) {
        List<Order> orders = orderService.getAllOrders();
        model.addAttribute("orders", status == null || status.isBlank() ? orders : orders.stream()
                .filter(o -> status.equals(o.getStatus())).toList());
        model.addAttribute("selectedStatus", status);
        model.addAttribute("currentUser", session.getAttribute("currentUser"));
        return "seller/orders";
    }

    @GetMapping("/orders/{id}")
    public String orderDetail(@PathVariable Long id, Model model, HttpSession session) {
        Order order = orderService.getOrderById(id);
        if (order == null) return "redirect:/seller/orders";
        model.addAttribute("order", order);
        model.addAttribute("currentUser", session.getAttribute("currentUser"));
        model.addAttribute("sellerView", true);
        return "order/order-detail";
    }

    @PostMapping("/orders/status")
    public String updateOrderStatus(@RequestParam Long orderId,
                                    @RequestParam String status,
                                    HttpSession session,
                                    RedirectAttributes ra) {
        boolean success = orderService.updateStatus(orderId, status);
        ra.addFlashAttribute(success ? "success" : "error",
                success ? "Cập nhật trạng thái đơn #" + orderId + " thành công!" : "Không thể chuyển trạng thái đơn hàng này.");
        return "redirect:/seller/orders";
    }

    @GetMapping("/products")
    public String manageProducts(@RequestParam(required = false) String keyword, Model model, HttpSession session) {
        List<Product> products = productService.getManagedProducts();
        model.addAttribute("products", keyword == null || keyword.isBlank() ? products : products.stream()
                .filter(p -> p.getName().toLowerCase(java.util.Locale.ROOT)
                        .contains(keyword.trim().toLowerCase(java.util.Locale.ROOT))).toList());
        model.addAttribute("keyword", keyword);
        model.addAttribute("categories", categoryService.getAllCategories());
        model.addAttribute("currentUser", session.getAttribute("currentUser"));
        return "seller/products";
    }

    @GetMapping("/products/add")
    public String addForm(Model model, HttpSession session) {
        model.addAttribute("product", new Product());
        model.addAttribute("categories", categoryService.getAllCategories());
        model.addAttribute("currentUser", session.getAttribute("currentUser"));
        return "seller/product-form";
    }

    @PostMapping("/products/save")
    public String saveProduct(@RequestParam(required = false) Long id,
                              @RequestParam String name,
                               @RequestParam(defaultValue = "") String description,
                              @RequestParam BigDecimal price,
                              @RequestParam Integer quantity,
                              @RequestParam(required = false) String image,
                               @RequestParam Long categoryId,
                               @RequestParam(defaultValue = "1") Integer status,
                              RedirectAttributes ra,
                              HttpSession session) {
        Product product = new Product();
        product.setId(id);
        product.setName(name);
        product.setDescription(description);
        product.setPrice(price);
        product.setQuantity(quantity);
        product.setImage(image);
        product.setCategoryId(categoryId);
        product.setStatus(status);

        if (categoryService.getCategoryById(categoryId) == null) {
            ra.addFlashAttribute("error", "Danh mục không tồn tại.");
            return "redirect:/seller/products";
        }

        boolean success;
        if (id == null) {
            success = productService.createProduct(product);
            ra.addFlashAttribute(success ? "success" : "error",
                    success ? "Thêm sản phẩm thành công!" : "Thêm sản phẩm thất bại!");
        } else {
            success = productService.updateProduct(product);
            ra.addFlashAttribute(success ? "success" : "error",
                    success ? "Cập nhật sản phẩm thành công!" : "Cập nhật thất bại!");
        }
        return "redirect:/seller/products";
    }

    @GetMapping("/products/edit/{id}")
    public String editForm(@PathVariable Long id, Model model, HttpSession session) {
        Product product = productService.getProductById(id);
        if (product == null) return "redirect:/seller/products";

        model.addAttribute("product", product);
        model.addAttribute("categories", categoryService.getAllCategories());
        model.addAttribute("currentUser", session.getAttribute("currentUser"));
        return "seller/product-form";
    }

    @PostMapping("/products/delete/{id}")
    public String delete(@PathVariable Long id, RedirectAttributes ra, HttpSession session) {
        boolean success = productService.deleteProduct(id);
        ra.addFlashAttribute(success ? "success" : "error",
                success ? "Đã ngừng bán sản phẩm. Lịch sử đơn hàng được giữ nguyên." : "Ngừng bán thất bại!");
        return "redirect:/seller/products";
    }
}
