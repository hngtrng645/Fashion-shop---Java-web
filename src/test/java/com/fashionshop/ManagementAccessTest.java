package com.fashionshop;

import com.fashionshop.config.ManagementAccessInterceptor;
import com.fashionshop.config.WebConfig;
import com.fashionshop.config.StorefrontAccessInterceptor;
import com.fashionshop.controller.*;
import com.fashionshop.model.*;
import com.fashionshop.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.time.LocalDateTime;
import java.util.ArrayList;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({AdminController.class, SellerController.class, AuthController.class, OrderController.class, ProductController.class})
@Import({WebConfig.class, ManagementAccessInterceptor.class, StorefrontAccessInterceptor.class})
class ManagementAccessTest {
    @Autowired MockMvc mvc;
    @MockBean ProductService productService;
    @MockBean CategoryService categoryService;
    @MockBean OrderService orderService;
    @MockBean UserService userService;
    @MockBean CartService cartService;
    @MockBean AdminActivityService activityService;

    private Product product;
    private Order order;

    @BeforeEach
    void setUp() {
        product = new Product(1L, "Áo thử nghiệm", "Mô tả", new BigDecimal("199000"), 3, "https://example.com/a.jpg", 1L);
        product.setStatus(1);
        Category category = new Category();
        category.setId(1L);
        category.setName("Áo thun");
        order = new Order();
        order.setId(7L);
        order.setUserId(3L);
        order.setUserFullName("Khách hàng");
        order.setTotalAmount(new BigDecimal("199000"));
        order.setStatus("PENDING");
        order.setDetails(List.of());
        when(productService.getManagedProducts()).thenReturn(List.of(product));
        when(productService.getAllProducts()).thenReturn(List.of(product));
        when(productService.getProductById(1L)).thenReturn(product);
        when(categoryService.getAllCategories()).thenReturn(List.of(category));
        when(categoryService.getCategoryById(1L)).thenReturn(category);
        when(orderService.getAllOrders()).thenReturn(List.of(order));
        when(orderService.getOrderById(7L)).thenReturn(order);
        when(userService.getAllUsers()).thenReturn(List.of(user("ADMIN"), user("SELLER"), user("USER")));
        when(userService.findById(3L)).thenReturn(user("USER"));
    }

    private User user(String role) {
        User user = new User();
        user.setId(switch (role) { case "ADMIN" -> 1L; case "SELLER" -> 2L; default -> 3L; });
        user.setUsername(role.toLowerCase());
        user.setFullName("Tài khoản " + role);
        user.setRole(role);
        return user;
    }

    private MockHttpSession session(String role) {
        User user = user(role);
        when(userService.findById(user.getId())).thenReturn(user);
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("currentUser", user);
        session.setAttribute("managementCsrf", "test-token");
        return session;
    }

    @Test
    void anonymousMustLogIn() throws Exception {
        mvc.perform(get("/seller/dashboard")).andExpect(redirectedUrl("/login"));
        mvc.perform(post("/seller/products/delete/1")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/admin/users")).andExpect(redirectedUrl("/login"));
        verifyNoInteractions(productService, orderService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "USER"})
    void nonSellerCannotReadOrWriteSellerArea(String role) throws Exception {
        MockHttpSession session = session(role);
        for (String path : List.of("/seller", "/seller/dashboard", "/seller/products", "/seller/products/add", "/seller/products/edit/1", "/seller/orders", "/seller/orders/7")) {
            mvc.perform(get(path).session(session)).andExpect(status().isForbidden());
        }
        for (String path : List.of("/seller/products/save", "/seller/products/delete/1", "/seller/orders/status")) {
            mvc.perform(post(path).session(session).param("_csrf", "test-token")).andExpect(status().isForbidden());
        }
        verifyNoInteractions(productService, orderService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"SELLER", "USER"})
    void nonAdminCannotManageAccountsOrRoles(String role) throws Exception {
        MockHttpSession session = session(role);
        mvc.perform(get("/admin/users").session(session)).andExpect(status().isForbidden());
        mvc.perform(get("/admin/roles").session(session)).andExpect(status().isForbidden());
        mvc.perform(get("/admin/activities").session(session)).andExpect(status().isForbidden());
        mvc.perform(post("/admin/users/role").session(session).param("_csrf", "test-token")
                .param("userId", "3").param("role", "SELLER")).andExpect(status().isForbidden());
        mvc.perform(post("/admin/categories/save").session(session).param("_csrf", "test-token")
                .param("name", "Áo")).andExpect(status().isForbidden());
        verify(userService, never()).updateRole(anyLong(), anyLong(), anyString(), anyString());
        verify(categoryService, never()).saveCategory(any());
    }

    @Test
    void sellerPagesRenderWithRealTemplatesAndData() throws Exception {
        MockHttpSession session = session("SELLER");
        for (String path : List.of("/seller/dashboard", "/seller/products", "/seller/products/add", "/seller/products/edit/1", "/seller/categories", "/seller/orders", "/seller/orders/7")) {
            mvc.perform(get(path).session(session)).andExpect(status().isOk())
                    .andExpect(content().string(containsString("/seller/")));
        }
        mvc.perform(get("/seller/products").param("keyword", "không tồn tại").session(session))
                .andExpect(model().attribute("products", List.of()));
        mvc.perform(get("/seller/orders").param("status", "COMPLETED").session(session))
                .andExpect(model().attribute("orders", List.of()));
        order.setStatus("COMPLETED");
        mvc.perform(get("/seller/orders").session(session)).andExpect(status().isOk())
                .andExpect(content().string(not(containsString("action=\"/seller/orders/status\""))));
    }

    @Test
    void adminPagesRenderWithoutSellingActionsAndLegacyMutationsAreGone() throws Exception {
        MockHttpSession session = session("ADMIN");
        for (String path : List.of("/admin/dashboard", "/admin/users", "/admin/activities", "/admin/users/3")) {
            mvc.perform(get(path).session(session)).andExpect(status().isOk())
                    .andExpect(content().string(not(containsString("href=\"/admin/products"))));
        }
        mvc.perform(post("/admin/products/save").session(session).param("_csrf", "test-token")).andExpect(status().isNotFound());
        mvc.perform(post("/admin/orders/status").session(session).param("_csrf", "test-token")).andExpect(status().isNotFound());
        mvc.perform(get("/admin/orders/7").session(session)).andExpect(status().isNotFound());
        mvc.perform(get("/admin/categories").session(session)).andExpect(status().isNotFound());
        mvc.perform(post("/admin/categories/save").session(session).param("_csrf", "test-token")).andExpect(status().isNotFound());
        mvc.perform(get("/admin/products/delete/1").session(session)).andExpect(status().isNotFound());
        verify(productService, never()).createProduct(any());
        verify(orderService, never()).updateStatus(anyLong(), anyString());
    }

    @Test
    void validSellerCanCreateEditStopSellingAndProcessOrders() throws Exception {
        MockHttpSession session = session("SELLER");
        when(productService.createProduct(any())).thenReturn(true);
        when(productService.updateProduct(any())).thenReturn(true);
        for (boolean edit : List.of(false, true)) {
            var request = post("/seller/products/save").session(session).param("_csrf", "test-token")
                    .param("name", "Áo mới").param("price", "250000").param("quantity", "10").param("categoryId", "1");
            if (edit) request.param("id", "1");
            mvc.perform(request).andExpect(redirectedUrl("/seller/products")).andExpect(flash().attributeExists("success"));
        }
        verify(productService).createProduct(argThat(p -> p.getStatus() == 1 && p.getQuantity() == 10));
        verify(productService).updateProduct(argThat(p -> p.getId() == 1L));
        mvc.perform(post("/seller/products/delete/1").session(session).param("_csrf", "test-token"))
                .andExpect(redirectedUrl("/seller/products"));
        verify(productService).deleteProduct(1L);
        mvc.perform(post("/seller/orders/status").session(session).param("_csrf", "test-token")
                .param("orderId", "7").param("status", "CONFIRMED")).andExpect(redirectedUrl("/seller/orders"));
        verify(orderService).updateStatus(7L, "CONFIRMED");
        mvc.perform(get("/seller/products/delete/1").session(session)).andExpect(status().isMethodNotAllowed());
    }

    @Test
    void managementWritesRequireCsrfAndRevokedSessionLosesAccessImmediately() throws Exception {
        MockHttpSession session = session("SELLER");
        mvc.perform(post("/seller/products/delete/1").session(session)).andExpect(status().isForbidden());
        mvc.perform(post("/seller/products/delete/1").session(session).param("_csrf", "wrong"))
                .andExpect(status().isForbidden());
        MockHttpSession admin = session("ADMIN");
        mvc.perform(post("/admin/users/role").session(admin).param("userId", "3").param("role", "SELLER"))
                .andExpect(status().isForbidden());
        User revoked = user("SELLER");
        revoked.setRole("USER");
        when(userService.findById(2L)).thenReturn(revoked);
        mvc.perform(post("/seller/products/delete/1").session(session).param("_csrf", "test-token"))
                .andExpect(status().isForbidden());
        verify(productService, never()).deleteProduct(anyLong());
    }

    @Test
    void pathParametersCannotDisguiseSellerRoutesAsAdminRoutes() throws Exception {
        mvc.perform(get("/seller;shop=1/products").session(session("ADMIN"))).andExpect(status().isForbidden());
        mvc.perform(post("/seller;shop=1/products/delete/1").session(session("ADMIN")).param("_csrf", "test-token"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/seller;shop=1/products").session(session("SELLER"))).andExpect(status().isOk());
        verify(productService, never()).deleteProduct(anyLong());
    }

    @Test
    void managementPageGeneratesTokenForANewSession() throws Exception {
        MockHttpSession session = session("SELLER");
        session.removeAttribute("managementCsrf");
        mvc.perform(get("/seller/products/add").session(session)).andExpect(status().isOk());
        assertNotNull(session.getAttribute("managementCsrf"));
        when(productService.deleteProduct(1L)).thenReturn(true);
        mvc.perform(post("/seller/products/delete/1").session(session)
                .param("_csrf", (String) session.getAttribute("managementCsrf")))
                .andExpect(redirectedUrl("/seller/products"));
        verify(productService).deleteProduct(1L);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "SELLER", "USER"})
    void loginRedirectsByRole(String role) throws Exception {
        when(userService.login("demo", "123456")).thenReturn(user(role));
        String expected = switch (role) { case "ADMIN" -> "/admin/dashboard"; case "SELLER" -> "/seller/dashboard"; default -> "/"; };
        mvc.perform(post("/login").param("username", "demo").param("password", "123456"))
                .andExpect(redirectedUrl(expected));
    }

    @Test
    void registrationCannotChooseSellerRole() throws Exception {
        when(userService.register(any())).thenReturn(true);
        mvc.perform(post("/register").param("username", "newuser").param("password", "123456")
                .param("fullName", "Người dùng mới").param("role", "SELLER")).andExpect(redirectedUrl("/login"));
        verify(userService).register(argThat(u -> "USER".equals(u.getRole())));
    }

    @Test
    void customerCannotSeeAnotherCustomersOrderAndInactiveProductIsHidden() throws Exception {
        MockHttpSession session = session("USER");
        order.setUserId(99L);
        mvc.perform(get("/orders/7").session(session)).andExpect(redirectedUrl("/orders"));
        product.setStatus(0);
        mvc.perform(get("/products/1")).andExpect(redirectedUrl("/products"));
    }

    @Test
    void adminCanChangeRoleWithReasonButOnlySellerCanSaveCategories() throws Exception {
        MockHttpSession session = session("ADMIN");
        when(userService.updateRole(1L, 3L, "SELLER", "Cấp quyền vận hành")).thenReturn(true);
        mvc.perform(post("/admin/users/role").session(session).param("_csrf", "test-token")
                .param("userId", "3").param("role", "SELLER").param("reason", "Cấp quyền vận hành")).andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attributeExists("success"));
        verify(userService).updateRole(1L, 3L, "SELLER", "Cấp quyền vận hành");
        mvc.perform(post("/seller/categories/save").session(session("SELLER")).param("_csrf", "test-token")
                .param("name", "Danh mục mới")).andExpect(redirectedUrl("/seller/categories"));
        verify(categoryService).saveCategory(argThat(c -> "Danh mục mới".equals(c.getName())));
    }

    @Test
    void adminDashboardContainsOnlyAccountAndAuditData() throws Exception {
        User locked = user("USER");
        locked.setLocked(true);
        when(userService.getAllUsers()).thenReturn(List.of(user("ADMIN"), user("SELLER"), locked));
        mvc.perform(get("/admin/dashboard").session(session("ADMIN"))).andExpect(status().isOk())
                .andExpect(model().attribute("userCount", 3)).andExpect(model().attribute("customerCount", 1L))
                .andExpect(model().attribute("sellerCount", 1L)).andExpect(model().attribute("lockedCount", 1L))
                .andExpect(content().string(not(containsString("Doanh thu"))))
                .andExpect(content().string(not(containsString("Tồn kho"))))
                .andExpect(content().string(not(containsString("Trạng thái dịch vụ"))))
                .andExpect(content().string(not(containsString("/admin/orders"))))
                .andExpect(content().string(not(containsString("/admin/categories"))));
        verifyNoInteractions(productService, categoryService, orderService);
    }

    @Test
    void accountsCanBeSearchedFilteredAndPaginatedWithoutExposingPasswords() throws Exception {
        MockHttpSession session = session("ADMIN");
        List<User> users = new ArrayList<>();
        users.add(user("ADMIN"));
        for (int i = 0; i < 20; i++) {
            User user = user("USER");
            user.setId(10L + i);
            user.setUsername("customer" + i);
            user.setPassword("DO_NOT_RENDER_PASSWORD");
            user.setLocked(i == 0);
            users.add(user);
        }
        when(userService.getAllUsers()).thenReturn(users);
        mvc.perform(get("/admin/users").session(session).param("role", "USER").param("page", "2"))
                .andExpect(status().isOk()).andExpect(model().attribute("totalUsers", 20))
                .andExpect(model().attribute("totalPages", 2)).andExpect(model().attribute("page", 2))
                .andExpect(content().string(not(containsString("DO_NOT_RENDER_PASSWORD"))))
                .andExpect(content().string(containsString("Trang trước")));
        mvc.perform(get("/admin/users").session(session).param("keyword", "CUSTOMER0").param("status", "LOCKED"))
                .andExpect(status().isOk()).andExpect(model().attribute("totalUsers", 1));
        mvc.perform(get("/admin/users").session(session).param("keyword", "không tồn tại").param("page", "999"))
                .andExpect(status().isOk()).andExpect(model().attribute("totalUsers", 0)).andExpect(model().attribute("page", 1));
        mvc.perform(get("/admin/roles").session(session).param("page", "2"))
                .andExpect(redirectedUrl("/admin/users?page=2"));
    }

    @Test
    void accountManagementIncludesRoleActionsWithoutASeparatePermissionsPage() throws Exception {
        MockHttpSession session = session("ADMIN");
        var result = mvc.perform(get("/admin/users").session(session)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Cấp quyền người bán")))
                .andExpect(content().string(containsString("Thu hồi quyền người bán")))
                .andExpect(content().string(not(containsString("href=\"/admin/roles\"")))).andReturn();
        List<String> roleForms = java.util.regex.Pattern.compile("<form\\b[^>]*action=\"/admin/users/role\"[^>]*>(.*?)</form>",
                        java.util.regex.Pattern.DOTALL).matcher(result.getResponse().getContentAsString()).results()
                .map(match -> match.group(1)).toList();
        assertEquals(2, roleForms.size());
        assertTrue(roleForms.stream().noneMatch(form -> form.contains("name=\"userId\" value=\"1\"")));
        assertTrue(roleForms.stream().allMatch(form -> form.contains("name=\"reason\"") && form.contains("required")));
        mvc.perform(get("/admin/roles").session(session).param("keyword", "user").param("page", "2"))
                .andExpect(redirectedUrl("/admin/users?keyword=user&page=2"));
        for (String path : List.of("/admin/dashboard", "/admin/users/3")) {
            mvc.perform(get(path).session(session)).andExpect(status().isOk())
                    .andExpect(content().string(not(containsString("/admin/roles"))));
        }
        mvc.perform(post("/admin/users/role").session(session).param("_csrf", "test-token")
                .param("userId", "3").param("role", "SELLER")).andExpect(status().isBadRequest());
        mvc.perform(post("/admin/users/role").session(session).param("_csrf", "test-token")
                .param("userId", "3").param("role", "SELLER").param("reason", "Không được duyệt"))
                .andExpect(redirectedUrl("/admin/users")).andExpect(flash().attributeExists("error"));
    }

    @Test
    void accountLockActionUsesSessionActorAndRequiresCsrfAndReason() throws Exception {
        MockHttpSession session = session("ADMIN");
        when(userService.setLocked(1L, 3L, true, "Vi phạm tài khoản")).thenReturn(true);
        mvc.perform(post("/admin/users/status").session(session).param("_csrf", "test-token")
                .param("actorId", "99").param("userId", "3").param("locked", "true").param("reason", "Vi phạm tài khoản"))
                .andExpect(redirectedUrl("/admin/users")).andExpect(flash().attributeExists("success"));
        verify(userService).setLocked(1L, 3L, true, "Vi phạm tài khoản");
        mvc.perform(post("/admin/users/status").session(session).param("userId", "3").param("locked", "false").param("reason", "Đã xác minh"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/users/status").session(session).param("_csrf", "test-token").param("userId", "3").param("locked", "true"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/admin/users/status").session(session("SELLER")).param("_csrf", "test-token"))
                .andExpect(status().isForbidden());
    }

    @Test
    void auditRendersRealEventsEscapesContentAndHasNoMutationEndpoints() throws Exception {
        AdminActivity activity = new AdminActivity();
        activity.setId(1L);
        activity.setCreatedAt(LocalDateTime.of(2026, 11, 25, 10, 30));
        activity.setActorUsername("admin");
        activity.setTargetUsername("user1");
        activity.setAction("LOCK_ACCOUNT");
        activity.setBeforeValue("ACTIVE");
        activity.setAfterValue("LOCKED");
        activity.setReason("<script>không thực thi</script>");
        when(activityService.getRecentActivities("user1", "LOCK_ACCOUNT", 200)).thenReturn(List.of(activity));
        MockHttpSession session = session("ADMIN");
        mvc.perform(get("/admin/activities").session(session).param("keyword", "user1").param("action", "LOCK_ACCOUNT"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("ACTIVE → LOCKED")))
                .andExpect(content().string(containsString("&lt;script&gt;")))
                .andExpect(content().string(not(containsString("<script>không thực thi"))));
        mvc.perform(post("/admin/activities/delete/1").session(session).param("_csrf", "test-token")).andExpect(status().isNotFound());
        mvc.perform(post("/admin/activities").session(session).param("_csrf", "test-token")).andExpect(status().isMethodNotAllowed());
    }

    @ParameterizedTest
    @ValueSource(strings = {"SELLER", "USER", "ADMIN"})
    void lockedAccountsLoseAccessToBothManagementAndStorefront(String role) throws Exception {
        MockHttpSession management = session(role);
        User locked = user(role);
        locked.setLocked(true);
        when(userService.findById(locked.getId())).thenReturn(locked);
        mvc.perform(get(role.equals("ADMIN") ? "/admin/dashboard" : "/seller/dashboard").session(management))
                .andExpect(redirectedUrl("/login"));
        assertTrue(management.isInvalid());
        MockHttpSession storefront = new MockHttpSession();
        storefront.setAttribute("currentUser", user(role));
        mvc.perform(get("/products/1").session(storefront)).andExpect(redirectedUrl("/login"));
        assertTrue(storefront.isInvalid());
        verifyNoInteractions(productService, orderService);
    }

    @Test
    void unlockingCannotRestoreStaleSessionsAndLockedLoginIsRejected() throws Exception {
        User unlocked = user("SELLER");
        unlocked.setSessionVersion(2);
        when(userService.findById(2L)).thenReturn(unlocked);
        MockHttpSession oldSession = new MockHttpSession();
        oldSession.setAttribute("currentUser", user("SELLER"));
        oldSession.setAttribute("sessionVersion", 0L);
        mvc.perform(get("/seller/dashboard").session(oldSession)).andExpect(redirectedUrl("/login"));
        assertTrue(oldSession.isInvalid());
        User locked = user("SELLER");
        locked.setLocked(true);
        when(userService.login("seller", "123456")).thenReturn(locked);
        mvc.perform(post("/login").param("username", "seller").param("password", "123456"))
                .andExpect(redirectedUrl("/login")).andExpect(flash().attributeExists("error"));
        when(userService.login("seller", "123456")).thenReturn(unlocked);
        var result = mvc.perform(post("/login").param("username", "seller").param("password", "123456"))
                .andExpect(redirectedUrl("/seller/dashboard")).andReturn();
        MockHttpSession fresh = (MockHttpSession) result.getRequest().getSession();
        assertEquals(2L, fresh.getAttribute("sessionVersion"));
        mvc.perform(get("/seller/dashboard").session(fresh)).andExpect(status().isOk());
    }
}
