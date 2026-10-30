package mk.ukim.finki.wp2026.repository;

import mk.ukim.finki.wp2026.model.Product;

import java.util.List;
import java.util.Optional;

public interface ProductRepository {
    Product save(Product product);

    List<Product> findAll();

    Optional<Product> findById(Long id);

    List<Product> search(String text);

    void delete(Long id);
}
