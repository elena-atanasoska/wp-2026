package mk.ukim.finki.wp2026.model.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class ProductAlreadyInShoppingCartException extends RuntimeException {
    public ProductAlreadyInShoppingCartException(Long productId, String username) {
        super(String.format("Product with id %d is already in the shopping cart of user %s.", productId, username));
    }
}
