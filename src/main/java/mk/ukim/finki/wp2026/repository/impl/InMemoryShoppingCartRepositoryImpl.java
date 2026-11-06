package mk.ukim.finki.wp2026.repository.impl;

import mk.ukim.finki.wp2026.bootstrap.DataHolder;
import mk.ukim.finki.wp2026.model.ShoppingCart;
import mk.ukim.finki.wp2026.model.enums.ShoppingCartStatus;
import mk.ukim.finki.wp2026.repository.ShoppingCartRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class InMemoryShoppingCartRepositoryImpl implements ShoppingCartRepository {
    @Override
    public ShoppingCart save(ShoppingCart shoppingCart) {
        DataHolder.shoppingCarts.removeIf(c -> c.getId().equals(shoppingCart.getId()));
        DataHolder.shoppingCarts.add(shoppingCart);
        return shoppingCart;
    }

    @Override
    public Optional<ShoppingCart> findById(Long id) {
        return DataHolder.shoppingCarts.stream()
                .filter(c -> c.getId().equals(id))
                .findFirst();
    }

    @Override
    public Optional<ShoppingCart> findByUsernameAndStatus(String username, ShoppingCartStatus status) {
        return DataHolder.shoppingCarts.stream()
                .filter(c -> c.getUser().getUsername().equals(username) && c.getStatus().equals(status))
                .findFirst();
    }
}
