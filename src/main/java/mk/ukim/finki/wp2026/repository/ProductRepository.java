package mk.ukim.finki.wp2026.repository;

import mk.ukim.finki.wp2026.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;

// JpaSpecificationExecutor adds findAll(Specification), findAll(Specification, Pageable), count(Specification)...
@Repository
public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {
    List<Product> findAllByNameContainingIgnoreCase(String name);
}
