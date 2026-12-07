package com.fashionshop.service.impl;

import com.fashionshop.dao.CartDAO;
import com.fashionshop.dao.ProductDAO;
import com.fashionshop.model.CartItem;
import com.fashionshop.model.Product;
import com.fashionshop.service.CartService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class CartServiceImpl implements CartService {

    private final CartDAO cartDAO;
    private final ProductDAO productDAO;

    public CartServiceImpl(CartDAO cartDAO, ProductDAO productDAO) {
        this.cartDAO = cartDAO;
        this.productDAO = productDAO;
    }

    @Override
    public List<CartItem> getCartItems(Long userId) {
        return cartDAO.findByUserId(userId);
    }

    @Override
    public boolean addToCart(Long userId, Long productId, int quantity) {
        if (quantity <= 0) return false;
        CartItem existing = cartDAO.findByUserAndProduct(userId, productId);
        long total = (long) quantity + (existing == null ? 0 : existing.getQuantity());
        if (!isAvailable(productId, total)) return false;
        return cartDAO.addItem(userId, productId, quantity);
    }

    @Override
    public boolean updateQuantity(Long userId, Long productId, int quantity) {
        if (quantity > 0 && !isAvailable(productId, quantity)) return false;
        return cartDAO.updateQuantity(userId, productId, quantity);
    }

    private boolean isAvailable(Long productId, long quantity) {
        Product product = productDAO.findById(productId);
        return product != null && Integer.valueOf(1).equals(product.getStatus())
                && quantity <= product.getQuantity();
    }

    @Override
    public boolean removeItem(Long userId, Long productId) {
        return cartDAO.removeItem(userId, productId);
    }

    @Override
    public boolean clearCart(Long userId) {
        return cartDAO.clearCart(userId);
    }

    @Override
    public int countItems(Long userId) {
        return cartDAO.countItems(userId);
    }

    @Override
    public BigDecimal getTotal(Long userId) {
        List<CartItem> items = cartDAO.findByUserId(userId);
        return items.stream()
                .map(CartItem::getSubTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
