package com.fashionshop.controller;

import com.fashionshop.model.User;
import com.fashionshop.service.AdminActivityService;
import com.fashionshop.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Locale;

@Controller
@RequestMapping("/admin")
public class AdminController {
    private final UserService userService;
    private final AdminActivityService activityService;

    public AdminController(UserService userService, AdminActivityService activityService) {
        this.userService = userService;
        this.activityService = activityService;
    }

    @ModelAttribute
    public void currentUser(Model model, HttpSession session) {
        model.addAttribute("currentUser", session.getAttribute("currentUser"));
    }

    @GetMapping({"", "/"})
    public String index() {
        return "redirect:/admin/dashboard";
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        List<User> users = userService.getAllUsers();
        model.addAttribute("userCount", users.size());
        model.addAttribute("customerCount", users.stream().filter(u -> "USER".equals(u.getRole())).count());
        model.addAttribute("sellerCount", users.stream().filter(u -> "SELLER".equals(u.getRole())).count());
        model.addAttribute("adminCount", users.stream().filter(u -> "ADMIN".equals(u.getRole())).count());
        model.addAttribute("lockedCount", users.stream().filter(User::isLocked).count());
        model.addAttribute("recentActivities", activityService.getRecentActivities("", "", 5));
        return "admin/dashboard";
    }

    @GetMapping("/users")
    public String users(@RequestParam(defaultValue = "") String keyword,
                        @RequestParam(defaultValue = "") String role,
                        @RequestParam(defaultValue = "") String status,
                        @RequestParam(defaultValue = "1") int page, Model model) {
        addUsers(model, keyword, role, status, page);
        return "admin/users";
    }

    @GetMapping("/users/{id}")
    public String userDetail(@PathVariable Long id, Model model) {
        User user = userService.findById(id);
        if (user == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Tài khoản không tồn tại");
        model.addAttribute("account", user);
        return "admin/user-detail";
    }

    @PostMapping("/users/status")
    public String updateStatus(@RequestParam Long userId, @RequestParam boolean locked, @RequestParam String reason,
                               HttpSession session, RedirectAttributes ra) {
        User actor = (User) session.getAttribute("currentUser");
        boolean success = userService.setLocked(actor.getId(), userId, locked, reason);
        ra.addFlashAttribute(success ? "success" : "error", success
                ? (locked ? "Đã khóa tài khoản và thu hồi các phiên truy cập." : "Đã mở khóa. Người dùng cần đăng nhập lại.")
                : "Không thể thay đổi trạng thái. Admin được bảo vệ; lý do phải từ 3–500 ký tự và trạng thái phải có thay đổi.");
        return "redirect:/admin/users";
    }

    @GetMapping("/roles")
    public String roles(@RequestParam(defaultValue = "") String keyword,
                        @RequestParam(defaultValue = "1") int page, RedirectAttributes ra) {
        // Giữ đường dẫn cũ cho bookmark; phân quyền được thao tác ngay trong quản lý tài khoản.
        if (!keyword.isBlank()) ra.addAttribute("keyword", keyword);
        if (page > 1) ra.addAttribute("page", page);
        return "redirect:/admin/users";
    }

    @PostMapping("/users/role")
    public String updateRole(@RequestParam Long userId, @RequestParam String role, @RequestParam String reason,
                             HttpSession session, RedirectAttributes ra) {
        User actor = (User) session.getAttribute("currentUser");
        boolean success = userService.updateRole(actor.getId(), userId, role, reason);
        ra.addFlashAttribute(success ? "success" : "error", success ? "Đã thay đổi quyền và thu hồi các phiên truy cập của tài khoản."
                : "Không thể đổi quyền. Chỉ cấp/thu hồi quyền Seller, không sửa Admin; lý do từ 3–500 ký tự và quyền phải có thay đổi.");
        return "redirect:/admin/users";
    }

    @GetMapping("/activities")
    public String activities(@RequestParam(defaultValue = "") String keyword,
                             @RequestParam(defaultValue = "") String action, Model model) {
        model.addAttribute("activities", activityService.getRecentActivities(keyword, action, 200));
        model.addAttribute("keyword", keyword);
        model.addAttribute("selectedAction", action);
        return "admin/activities";
    }

    private void addUsers(Model model, String keyword, String role, String status, int page) {
        String query = keyword.trim().toLowerCase(Locale.ROOT);
        List<User> users = userService.getAllUsers().stream()
                .filter(u -> role.isBlank() || role.equals(u.getRole()))
                .filter(u -> status.isBlank() || ("LOCKED".equals(status) ? u.isLocked() : "ACTIVE".equals(status) && !u.isLocked()))
                .filter(u -> (u.getUsername() + " " + u.getFullName() + " " + (u.getEmail() == null ? "" : u.getEmail()))
                        .toLowerCase(Locale.ROOT).contains(query)).toList();
        int totalPages = Math.max(1, (users.size() + 14) / 15);
        int currentPage = Math.max(1, Math.min(page, totalPages));
        int start = (currentPage - 1) * 15;
        model.addAttribute("users", users.subList(start, Math.min(start + 15, users.size())));
        model.addAttribute("totalUsers", users.size());
        model.addAttribute("page", currentPage);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("keyword", keyword);
        model.addAttribute("selectedRole", role);
        model.addAttribute("selectedStatus", status);
    }
}
