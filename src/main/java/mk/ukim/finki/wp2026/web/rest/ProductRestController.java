package mk.ukim.finki.wp2026.web.rest;

import jakarta.servlet.http.HttpServletRequest;
import mk.ukim.finki.wp2026.model.Product;
import mk.ukim.finki.wp2026.model.dto.ProductForm;
import mk.ukim.finki.wp2026.service.ProductService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductRestController {
    private final ProductService productService;

    public ProductRestController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    public List<Product> list() {
        return this.productService.listProducts();
    }

    @GetMapping("/{id}")
    public Product get(@PathVariable Long id) {
        return this.productService.findById(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SELLER')")
    public Product create(@RequestBody ProductForm body, HttpServletRequest request) {
        return this.productService.create(body.name(), body.price(), body.quantity(), body.level(),
                body.categoryId(), body.manufacturerId(), request.getRemoteUser());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('SELLER') and @productSecurity.isOwner(#id, authentication.name))")
    public Product update(@PathVariable Long id, @RequestBody ProductForm body) {
        return this.productService.update(id, body.name(), body.price(), body.quantity(), body.level(),
                body.categoryId(), body.manufacturerId());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('SELLER') and @productSecurity.isOwner(#id, authentication.name))")
    public void delete(@PathVariable Long id) {
        this.productService.delete(id);
    }
}
