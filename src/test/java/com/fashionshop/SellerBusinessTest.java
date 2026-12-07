package com.fashionshop;

import com.fashionshop.dao.*;
import com.fashionshop.controller.AiController;
import com.fashionshop.model.*;
import com.fashionshop.service.impl.*;
import com.fashionshop.service.ProductService;
import com.fashionshop.service.QdrantService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class SellerBusinessTest {
    @Test
    void roleChangesAreRestrictedAndRegistrationAlwaysCreatesCustomers() {
        UserDAO dao = mock(UserDAO.class);
        UserServiceImpl service = new UserServiceImpl(dao);
        User admin = new User();
        admin.setRole("ADMIN");
        when(dao.findById(1L)).thenReturn(admin);
        assertFalse(service.updateRole(1L, 1L, "USER", "Thu hồi quyền"));
        assertFalse(service.updateRole(1L, 2L, "ADMIN", "Cấp quyền"));
        assertFalse(service.updateRole(1L, 2L, "OWNER", "Cấp quyền"));
        verify(dao, never()).updateAccess(anyLong(), anyLong(), any(), any(), anyString());
        User customer = new User();
        customer.setRole("USER");
        when(dao.findById(2L)).thenReturn(customer);
        when(dao.updateAccess(1L, 2L, "SELLER", null, "Cấp quyền")).thenReturn(true);
        assertTrue(service.updateRole(1L, 2L, "SELLER", "Cấp quyền"));
        when(dao.updateAccess(1L, 2L, "USER", null, "Thu hồi quyền")).thenReturn(true);
        assertTrue(service.updateRole(1L, 2L, "USER", "Thu hồi quyền"));
        customer.setUsername("newuser");
        customer.setRole("SELLER");
        service.register(customer);
        verify(dao).insert(argThat(u -> "USER".equals(u.getRole())));
    }

    @Test
    void storefrontHidesInactiveProductsButSellerCanManageThem() {
        ProductDAO dao = mock(ProductDAO.class);
        ProductServiceImpl service = new ProductServiceImpl(dao);
        Product active = product();
        Product inactive = product();
        inactive.setStatus(0);
        when(dao.findAll()).thenReturn(List.of(active, inactive));
        assertEquals(List.of(active), service.getAllProducts());
        assertEquals(List.of(active, inactive), service.getManagedProducts());
    }

    @Test
    void createAndEditBothValidateStockPriceAndStatus() {
        ProductDAO dao = mock(ProductDAO.class);
        ProductServiceImpl service = new ProductServiceImpl(dao);
        Product product = product();
        product.setQuantity(-1);
        assertFalse(service.createProduct(product));
        assertFalse(service.updateProduct(product));
        product.setQuantity(10);
        product.setPrice(BigDecimal.ZERO);
        assertFalse(service.updateProduct(product));
        product.setPrice(BigDecimal.TEN);
        product.setStatus(5);
        assertFalse(service.createProduct(product));
        verifyNoInteractions(dao);
    }

    @Test
    void inactiveAndOutOfStockProductsCannotBeAddedToCartOrCheckedOut() {
        ProductDAO products = mock(ProductDAO.class);
        CartDAO cart = mock(CartDAO.class);
        OrderDAO orders = mock(OrderDAO.class);
        CartServiceImpl cartService = new CartServiceImpl(cart, products);
        OrderServiceImpl orderService = new OrderServiceImpl(orders, cart, products);
        Product product = product();
        product.setStatus(0);
        when(products.findById(1L)).thenReturn(product);
        CartItem item = new CartItem();
        item.setProductId(1L);
        item.setProduct(product);
        item.setQuantity(1);
        when(cart.findByUserId(3L)).thenReturn(List.of(item));
        assertFalse(cartService.addToCart(3L, 1L, 1));
        assertFalse(cartService.updateQuantity(3L, 1L, 1));
        assertNull(orderService.placeOrder(3L, "Hà Nội", "0901234567", ""));
        product.setStatus(1);
        product.setQuantity(0);
        assertFalse(cartService.addToCart(3L, 1L, 1));
        assertNull(orderService.placeOrder(3L, "Hà Nội", "0901234567", ""));
        verify(cart, never()).addItem(anyLong(), anyLong(), anyInt());
        verifyNoInteractions(orders);
    }

    @Test
    void terminalOrdersCannotBeReopenedAndInvalidStatusesAreRejected() {
        OrderDAO dao = mock(OrderDAO.class);
        OrderServiceImpl service = new OrderServiceImpl(dao, mock(CartDAO.class), mock(ProductDAO.class));
        Order order = new Order();
        when(dao.findById(7L)).thenReturn(order);
        for (String status : List.of("COMPLETED", "CANCELLED")) {
            order.setStatus(status);
            assertFalse(service.updateStatus(7L, "PENDING"));
            assertFalse(service.updateStatus(7L, "CANCELLED"));
        }
        order.setStatus("PENDING");
        assertFalse(service.updateStatus(7L, "INVALID"));
        assertFalse(service.updateStatus(7L, "COMPLETED"));
        verify(dao, never()).updateStatus(anyLong(), anyString());
        when(dao.updateStatus(7L, "CONFIRMED")).thenReturn(true);
        assertTrue(service.updateStatus(7L, "CONFIRMED"));
    }

    private Product product() {
        Product product = new Product(1L, "Áo thử nghiệm", "", BigDecimal.TEN, 10, "", 1L);
        product.setStatus(1);
        return product;
    }

    @Test
    void aiUsesFreshProductsAndEscapesSellerContentInsteadOfTrustingVectorCache() {
        ProductService products = mock(ProductService.class);
        QdrantService vectors = mock(QdrantService.class);
        Product current = product();
        current.setName("<script>alert('x')</script>");
        Product stale = product();
        stale.setId(99L);
        stale.setName("Sản phẩm đã ngừng bán");
        when(products.getAllProducts()).thenReturn(List.of(current));
        when(vectors.searchSimilarProducts(anyString(), eq(4))).thenReturn(List.of(stale, current));
        String answer = new AiController(products, vectors).ask("tìm trang phục", new MockHttpSession()).get("answer").toString();
        assertFalse(answer.contains("Sản phẩm đã ngừng bán"));
        assertFalse(answer.contains("<script>"));
        assertTrue(answer.contains("&lt;script&gt;"));
        assertTrue(answer.contains("/products/1"));
    }
}
