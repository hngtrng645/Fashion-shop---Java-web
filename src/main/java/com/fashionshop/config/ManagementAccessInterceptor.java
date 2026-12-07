package com.fashionshop.config;

import com.fashionshop.model.User;
import com.fashionshop.controller.SellerController;
import com.fashionshop.service.UserService;
import com.fashionshop.util.SessionAccess;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.method.HandlerMethod;

import java.util.UUID;

@Component
public class ManagementAccessInterceptor implements HandlerInterceptor {
    private final UserService userService;

    public ManagementAccessInterceptor(UserService userService) {
        this.userService = userService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        HttpSession session = request.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("currentUser");
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return false;
        }

        // Đọc lại quyền để việc thu hồi quyền có hiệu lực cả với phiên đang đăng nhập.
        user = userService.findById(user.getId());
        if (!SessionAccess.isValid(session, user)) {
            session.invalidate();
            response.sendRedirect(request.getContextPath() + "/login");
            return false;
        }
        session.setAttribute("currentUser", user);
        // Dựa vào controller thực sự được gọi, không dựa vào URL thô (có thể chứa path parameters).
        String requiredRole = handler instanceof HandlerMethod method
                && SellerController.class.isAssignableFrom(method.getBeanType()) ? "SELLER" : "ADMIN";
        if (!requiredRole.equals(user.getRole())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Bạn không có quyền truy cập khu vực này.");
            return false;
        }

        String token = (String) session.getAttribute("managementCsrf");
        if (token == null) {
            token = UUID.randomUUID().toString();
            session.setAttribute("managementCsrf", token);
        }
        if (!"GET".equals(request.getMethod()) && !"HEAD".equals(request.getMethod())
                && !token.equals(request.getParameter("_csrf"))) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Phiên thao tác không hợp lệ. Vui lòng tải lại trang.");
            return false;
        }
        return true;
    }
}
