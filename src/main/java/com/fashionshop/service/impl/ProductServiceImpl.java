package com.fashionshop.service.impl;

import com.fashionshop.dao.ProductDAO;
import com.fashionshop.model.Product;
import com.fashionshop.service.ProductService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProductServiceImpl implements ProductService {

    private final ProductDAO productDAO;

    public ProductServiceImpl(ProductDAO productDAO) {
        this.productDAO = productDAO;
    }

    @Override
    public List<Product> getAllProducts() {
        return productDAO.findAll().stream().filter(p -> Integer.valueOf(1).equals(p.getStatus())).toList();
    }

    @Override
    public List<Product> getManagedProducts() {
        return productDAO.findAll();
    }

    @Override
    public Product getProductById(Long id) {
        return productDAO.findById(id);
    }

    @Override
    public List<Product> getProductsByCategory(Long categoryId) {
        return productDAO.findByCategory(categoryId);
    }

    @Override
    public List<Product> searchProducts(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return getAllProducts();
        }
        return productDAO.search(keyword);
    }

    @Override
    public boolean createProduct(Product product) {
        if (!isValid(product)) return false;
        return productDAO.insert(product);
    }

    @Override
    public boolean updateProduct(Product product) {
        if (product.getId() == null || !isValid(product)) return false;
        return productDAO.update(product);
    }

    private boolean isValid(Product product) {
        return product.getName() != null && product.getName().trim().length() >= 3
                && product.getName().length() <= 200 && product.getPrice() != null
                && product.getPrice().signum() > 0 && product.getQuantity() != null
                && product.getQuantity() >= 0 && product.getCategoryId() != null
                && (Integer.valueOf(0).equals(product.getStatus()) || Integer.valueOf(1).equals(product.getStatus()))
                && (product.getImage() == null || product.getImage().isBlank()
                    || (product.getImage().length() <= 500 && product.getImage().matches("(?i)^https?://[^\\s]+$")));
    }

    @Override
    public boolean deleteProduct(Long id) {
        return productDAO.delete(id);
    }

    @Override
    public int countProducts() {
        return productDAO.count();
    }
}
