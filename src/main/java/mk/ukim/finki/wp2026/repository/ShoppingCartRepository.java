package mk.ukim.finki.wp2026.repository;

import mk.ukim.finki.wp2026.model.ShoppingCart;
import mk.ukim.finki.wp2026.model.enums.ShoppingCartStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ShoppingCartRepository extends JpaRepository<ShoppingCart, Long> {
    Optional<ShoppingCart> findByUserUsernameAndStatus(String username, ShoppingCartStatus status);
}
