package mk.ukim.finki.wp2026.service;

import mk.ukim.finki.wp2026.model.Product;
import mk.ukim.finki.wp2026.model.ShoppingCart;

import java.util.List;

public interface ShoppingCartService {
    ShoppingCart getActiveShoppingCart(String username);

    List<Product> listAllProductsInShoppingCart(Long cartId);

    ShoppingCart addProductToShoppingCart(String username, Long productId);

    Double getTotalPrice(Long cartId);
}
