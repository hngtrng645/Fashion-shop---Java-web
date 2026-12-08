package com.fashionshop;

import com.fashionshop.config.ManagementAccessInterceptor;
import com.fashionshop.config.StorefrontAccessInterceptor;
import com.fashionshop.config.WebConfig;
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
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({HomeController.class, ProductController.class, AiController.class, UserController.class,
        CartController.class, OrderController.class, SellerController.class, AdminController.class})
@Import({WebConfig.class, ManagementAccessInterceptor.class, StorefrontAccessInterceptor.class})
class StorefrontAccessTest {
    @Autowired MockMvc mvc;
    @MockBean ProductService productService;
    @MockBean CategoryService categoryService;
    @MockBean OrderService orderService;
    @MockBean CartService cartService;
    @MockBean UserService userService;
    @MockBean QdrantService qdrantService;
    @MockBean AdminActivityService activityService;

    @BeforeEach
    void setUp() {
        Product product = new Product(1L, "Áo thử nghiệm", "Cotton", new BigDecimal("199000"), 10,
                "https://example.com/product.jpg", 1L);
        product.setStatus(1);
        product.setCategoryName("Áo thun");
        Category category = new Category();
        category.setId(1L);
        category.setName("Áo thun");
        when(productService.getAllProducts()).thenReturn(List.of(product));
        when(productService.getManagedProducts()).thenReturn(List.of(product));
        when(productService.getProductById(1L)).thenReturn(product);
        when(categoryService.getAllCategories()).thenReturn(List.of(category));
        when(qdrantService.searchSimilarProducts(anyString(), eq(4))).thenReturn(List.of(product));
        when(qdrantService.getQdrantStatus()).thenReturn(Map.of());

        CartItem item = new CartItem();
        item.setId(1L);
        item.setProductId(1L);
        item.setQuantity(1);
        item.setProduct(product);
        when(cartService.getCartItems(anyLong())).thenReturn(List.of(item));
        when(cartService.getTotal(anyLong())).thenReturn(product.getPrice());
        when(cartService.countItems(anyLong())).thenReturn(1);
        when(cartService.addToCart(anyLong(), anyLong(), anyInt())).thenReturn(true);
        when(cartService.updateQuantity(anyLong(), anyLong(), anyInt())).thenReturn(true);
        when(cartService.removeItem(anyLong(), anyLong())).thenReturn(true);

        Order order = new Order();
        order.setId(7L);
        order.setUserId(3L);
        order.setUserFullName("Khách hàng");
        order.setTotalAmount(product.getPrice());
        order.setStatus("PENDING");
        order.setDetails(List.of());
        when(orderService.getOrderById(7L)).thenReturn(order);
        when(orderService.getOrdersByUser(anyLong())).thenReturn(List.of(order));
        when(orderService.placeOrder(anyLong(), anyString(), anyString(), any(), any(), any())).thenReturn(7L);
    }

    private User user(String role) {
        User user = new User();
        user.setId(switch (role) { case "ADMIN" -> 1L; case "SELLER" -> 2L; default -> 3L; });
        user.setRole(role);
        user.setUsername(role.toLowerCase());
        user.setFullName("Tài khoản " + role);
        user.setEmail("demo@example.com");
        return user;
    }

    private MockHttpSession session(String role) {
        User user = user(role);
        when(userService.findById(user.getId())).thenReturn(user);
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("currentUser", user);
        return session;
    }

    @ParameterizedTest
    @ValueSource(strings = {"SELLER", "ADMIN"})
    void staffCannotAccessAnyCustomerShoppingEndpoint(String role) throws Exception {
        MockHttpSession session = session(role);
        for (String path : List.of("/cart", "/cart/remove/1", "/checkout", "/orders", "/orders/7")) {
            mvc.perform(get(path).session(session)).andExpect(status().isForbidden());
        }
        for (String path : List.of("/cart/add", "/cart/update", "/cart/api/update", "/checkout")) {
            mvc.perform(post(path).session(session).param("productId", "1").param("quantity", "1")
                    .param("shippingAddress", "Hà Nội").param("phone", "0901234567")
                    .param("role", "USER")).andExpect(status().isForbidden());
        }
        mvc.perform(post("/cart;view=customer/add").session(session).param("productId", "1"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(cartService, orderService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"SELLER", "ADMIN"})
    void staffCanBrowseButAllShoppingControlsAreHidden(String role) throws Exception {
        MockHttpSession session = session(role);
        String dashboard = role.equals("SELLER") ? "/seller/dashboard" : "/admin/dashboard";
        for (String path : List.of("/", "/products", "/products/1", "/ai/chat")) {
            mvc.perform(get(path).session(session)).andExpect(status().isOk())
                    .andExpect(content().string(not(containsString("action=\"/cart/add\""))))
                    .andExpect(content().string(not(containsString("href=\"/cart\""))))
                    .andExpect(content().string(not(containsString("href=\"/orders\""))))
                    .andExpect(content().string(containsString("Quay về quản lý")))
                    .andExpect(content().string(containsString(dashboard)));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"SELLER", "ADMIN"})
    void staffProfilesHaveCorrectRolesAndNoCustomerWidgets(String role) throws Exception {
        MockHttpSession session = session(role);
        mvc.perform(get("/profile").session(session)).andExpect(status().isOk())
                .andExpect(content().string(containsString(role.equals("SELLER") ? "Người bán" : "Quản trị viên")))
                .andExpect(content().string(containsString("Địa chỉ liên hệ")))
                .andExpect(content().string(containsString("action=\"/profile/update\"")))
                .andExpect(content().string(containsString("action=\"/profile/change-password\"")))
                .andExpect(content().string(not(containsString("Khách hàng thành viên"))))
                .andExpect(content().string(not(containsString("Đơn hàng của tôi"))))
                .andExpect(content().string(not(containsString("Đơn hàng đã đặt"))))
                .andExpect(content().string(not(containsString("Tổng tiền chi tiêu"))))
                .andExpect(content().string(not(containsString("VIP Member"))))
                .andExpect(content().string(not(containsString("Địa chỉ giao hàng mặc định"))))
                .andExpect(content().string(not(containsString("href=\"/cart\""))));
        verify(orderService, never()).getOrdersByUser(anyLong());
    }

    @ParameterizedTest
    @ValueSource(strings = {"SELLER", "ADMIN"})
    void staffCanStillEditContactInformationAndChangePassword(String role) throws Exception {
        MockHttpSession session = session(role);
        when(userService.updateProfile(any())).thenReturn(true);
        when(userService.changePassword(anyLong(), eq("oldpass"), eq("newpass"))).thenReturn(true);
        mvc.perform(post("/profile/update").session(session).param("fullName", "Tên mới")
                        .param("email", "new@example.com").param("address", "Hà Nội"))
                .andExpect(redirectedUrl("/profile")).andExpect(flash().attributeExists("success"));
        mvc.perform(post("/profile/change-password").session(session).param("oldPassword", "oldpass")
                        .param("newPassword", "newpass").param("confirmPassword", "newpass"))
                .andExpect(redirectedUrl("/profile")).andExpect(flash().attributeExists("passwordSuccess"));
        verify(userService).updateProfile(argThat(u -> role.equals(u.getRole()) && "Tên mới".equals(u.getFullName())));
    }

    @Test
    void customersRetainShoppingControlsProfileWidgetsAndCompletePurchaseFlow() throws Exception {
        MockHttpSession session = session("USER");
        for (String path : List.of("/", "/products", "/products/1")) {
            mvc.perform(get(path).session(session)).andExpect(status().isOk())
                    .andExpect(content().string(containsString("action=\"/cart/add\"")));
        }
        mvc.perform(get("/profile").session(session)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Khách hàng thành viên")))
                .andExpect(content().string(containsString("Tổng tiền chi tiêu")))
                .andExpect(content().string(containsString("Địa chỉ giao hàng mặc định")));
        mvc.perform(post("/cart/add").session(session).param("productId", "1").param("quantity", "1"))
                .andExpect(redirectedUrl("/cart"));
        mvc.perform(get("/cart").session(session)).andExpect(status().isOk());
        mvc.perform(post("/cart/update").session(session).param("productId", "1").param("quantity", "2"))
                .andExpect(redirectedUrl("/cart"));
        mvc.perform(post("/cart/api/update").session(session).param("productId", "1").param("quantity", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true));
        mvc.perform(get("/checkout").session(session)).andExpect(status().isOk());
        mvc.perform(post("/checkout").session(session).param("shippingAddress", "Hà Nội").param("phone", "0901234567"))
                .andExpect(redirectedUrl("/orders/7"));
        verify(orderService).placeOrder(3L, "Hà Nội", "0901234567", null, "COD", null);
        mvc.perform(get("/orders").session(session)).andExpect(status().isOk());
        mvc.perform(get("/orders/7").session(session)).andExpect(status().isOk());
        mvc.perform(get("/cart/remove/1").session(session)).andExpect(redirectedUrl("/cart"));
    }
    @Test
    void guestsCanBrowseButMustLogInBeforeShopping() throws Exception {
        mvc.perform(get("/products/1")).andExpect(status().isOk())
                .andExpect(content().string(containsString("action=\"/cart/add\"")));
        mvc.perform(get("/cart")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/checkout")).andExpect(redirectedUrl("/login"));
        mvc.perform(post("/cart/api/update").param("productId", "1").param("quantity", "1"))
                .andExpect(redirectedUrl("/login"));
        mvc.perform(post("/checkout").param("shippingAddress", "Hà Nội").param("phone", "0901234567"))
                .andExpect(redirectedUrl("/login"));
        verifyNoInteractions(cartService, orderService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"SELLER", "ADMIN", "USER"})
    void aiProductCardsRespectRole(String role) throws Exception {
        var result = mvc.perform(post("/ai/ask").session(session(role)).param("message", "tìm trang phục"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.answer").value(containsString("/products/1")));
        result.andExpect(jsonPath("$.answer").value(role.equals("USER")
                ? containsString("action='/cart/add'") : not(containsString("/cart/add"))));
    }

    @Test
    void promotedCustomerCannotBuyUsingAnOldSessionOrSpoofedRole() throws Exception {
        MockHttpSession session = session("USER");
        User promoted = user("USER");
        promoted.setRole("SELLER");
        when(userService.findById(3L)).thenReturn(promoted);
        mvc.perform(get("/products/1").session(session)).andExpect(status().isOk())
                .andExpect(content().string(not(containsString("action=\"/cart/add\""))));
        mvc.perform(post("/checkout").session(session).param("role", "USER")
                        .param("shippingAddress", "Hà Nội").param("phone", "0901234567"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(cartService, orderService);
    }

    @Test
    void onlySellerCanAccessStaffOrderDetails() throws Exception {
        mvc.perform(get("/admin/orders/7").session(session("ADMIN"))).andExpect(status().isNotFound());
        mvc.perform(get("/seller/orders/7").session(session("SELLER"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("/seller/orders")))
                .andExpect(content().string(not(containsString("href=\"/cart\""))));
        mvc.perform(get("/admin/orders/7").session(session("USER"))).andExpect(status().isForbidden());
    }
}