package mk.ukim.finki.wp2026.config;

import mk.ukim.finki.wp2026.repository.ProductRepository;
import org.springframework.stereotype.Component;

// A bean that @PreAuthorize can call by its name: @productSecurity.isOwner(#id, authentication.name)
@Component("productSecurity")
public class ProductSecurity {
    private final ProductRepository productRepository;

    public ProductSecurity(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    // Is the user with this username the owner of the product with this id?
    // A product that doesn't exist, or has no owner, belongs to nobody.
    public boolean isOwner(Long productId, String username) {
        return this.productRepository.findById(productId)
                .map(product -> product.getOwner() != null
                        && product.getOwner().getUsername().equals(username))
                .orElse(false);
    }
}
