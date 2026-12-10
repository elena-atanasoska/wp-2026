package mk.ukim.finki.wp2026.service;

import mk.ukim.finki.wp2026.model.Product;
import mk.ukim.finki.wp2026.model.enums.ProductLevel;
import org.springframework.data.domain.Page;

import java.util.List;

public interface ProductService {
    List<Product> listProducts();

    Product findById(Long id);

    Product create(String name, Double price, Integer quantity, ProductLevel level, Long categoryId, Long manufacturerId, String ownerUsername);

    Product update(Long id, String name, Double price, Integer quantity, ProductLevel level, Long categoryId, Long manufacturerId);

    void delete(Long id);

    void toggleProductStatus(Long id);

    List<Product> searchProducts(String text);

    Page<Product> find(String name, Long categoryId, Long manufacturerId, ProductLevel level, Integer pageNum, Integer pageSize);
}
