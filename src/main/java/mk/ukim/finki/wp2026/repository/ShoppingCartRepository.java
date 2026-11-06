package mk.ukim.finki.wp2026.repository;

import mk.ukim.finki.wp2026.model.ShoppingCart;
import mk.ukim.finki.wp2026.model.enums.ShoppingCartStatus;

import java.util.Optional;

public interface ShoppingCartRepository {
    ShoppingCart save(ShoppingCart shoppingCart);

    Optional<ShoppingCart> findById(Long id);

    Optional<ShoppingCart> findByUsernameAndStatus(String username, ShoppingCartStatus status);
}
