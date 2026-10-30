package mk.ukim.finki.wp2026.repository.impl;

import mk.ukim.finki.wp2026.bootstrap.DataHolder;
import mk.ukim.finki.wp2026.model.Product;
import mk.ukim.finki.wp2026.repository.ProductRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class InMemoryProductRepositoryImpl implements ProductRepository {
    @Override
    public Product save(Product product) {
        DataHolder.products.removeIf(p -> p.getId().equals(product.getId()));
        DataHolder.products.add(product);
        return product;
    }

    @Override
    public List<Product> findAll() {
        return DataHolder.products;
    }

    @Override
    public Optional<Product> findById(Long id) {
        return DataHolder.products.stream()
                .filter(p -> p.getId().equals(id))
                .findFirst();
    }

    @Override
    public List<Product> search(String text) {
        return DataHolder.products.stream()
                .filter(p -> p.getName().contains(text))
                .toList();
    }

    @Override
    public void delete(Long id) {
        DataHolder.products.removeIf(p -> p.getId().equals(id));
    }
}
