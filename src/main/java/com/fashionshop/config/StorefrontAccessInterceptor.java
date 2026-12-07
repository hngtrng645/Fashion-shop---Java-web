package com.fashionshop.config;

import com.fashionshop.controller.CartController;
import com.fashionshop.controller.OrderController;
import com.fashionshop.model.User;
import com.fashionshop.service.UserService;
import com.fashionshop.util.SessionAccess;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class StorefrontAccessInterceptor implements HandlerInterceptor {
    private final UserService userService;

    public StorefrontAccessInterceptor(UserService userService) {
        this.userService = userService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (!(handler instanceof HandlerMethod method)) return true;
        boolean customerOnly = CartController.class.isAssignableFrom(method.getBeanType())
                || OrderController.class.isAssignableFrom(method.getBeanType());
        HttpSession session = request.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("currentUser");
        if (user != null) {
            // Đồng bộ quyền cả khi xem cửa hàng: tài khoản vừa được cấp SELLER không thể dùng phiên USER cũ để mua.
            user = userService.findById(user.getId());
            if (!SessionAccess.isValid(session, user)) {
                session.invalidate();
                response.sendRedirect(request.getContextPath() + "/login");
                return false;
            }
            session.setAttribute("currentUser", user);
        }
        if (!customerOnly) return true;
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return false;
        }
        if (!"USER".equals(user.getRole())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Chỉ tài khoản khách hàng được sử dụng giỏ hàng và đặt mua sản phẩm.");
            return false;
        }
        return true;
    }
}
