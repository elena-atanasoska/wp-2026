package mk.ukim.finki.wp2026.service.impl;

import mk.ukim.finki.wp2026.model.Category;
import mk.ukim.finki.wp2026.model.Manufacturer;
import mk.ukim.finki.wp2026.model.Product;
import mk.ukim.finki.wp2026.model.User;
import mk.ukim.finki.wp2026.model.enums.ProductLevel;
import mk.ukim.finki.wp2026.model.exceptions.InvalidArgumentsException;
import mk.ukim.finki.wp2026.model.exceptions.ProductNotFoundException;
import mk.ukim.finki.wp2026.repository.ProductRepository;
import mk.ukim.finki.wp2026.service.CategoryService;
import mk.ukim.finki.wp2026.service.ManufacturerService;
import mk.ukim.finki.wp2026.service.ProductService;
import mk.ukim.finki.wp2026.service.UserService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.util.List;

import static mk.ukim.finki.wp2026.service.FieldFilterSpecification.filterContainsText;
import static mk.ukim.finki.wp2026.service.FieldFilterSpecification.filterEquals;

@Service
public class ProductServiceImpl implements ProductService {
    private final ProductRepository productRepository;
    private final CategoryService categoryService;
    private final ManufacturerService manufacturerService;
    private final UserService userService;

    public ProductServiceImpl(ProductRepository productRepository,
                              CategoryService categoryService,
                              ManufacturerService manufacturerService,
                              UserService userService) {
        this.productRepository = productRepository;
        this.categoryService = categoryService;
        this.manufacturerService = manufacturerService;
        this.userService = userService;
    }

    @Override
    public List<Product> listProducts() {
        return this.productRepository.findAll();
    }

    @Override
    public Product findById(Long id) {
        return this.productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
    }

    @Override
    public Product create(String name, Double price, Integer quantity, ProductLevel level, Long categoryId, Long manufacturerId, String ownerUsername) {
        if (name == null || name.isBlank() ||
                price == null ||
                quantity == null ||
                level == null ||
                categoryId == null ||
                manufacturerId == null) {
            throw new InvalidArgumentsException();
        }

        if (price <= 0) {
            throw new InvalidArgumentsException("Price must be greater than zero.");
        }

        if (quantity < 0) {
            throw new InvalidArgumentsException("Quantity cannot be negative.");
        }

        Category category = this.categoryService.findById(categoryId);
        Manufacturer manufacturer = this.manufacturerService.findById(manufacturerId);
        // The logged-in user who adds the product becomes its owner
        User owner = this.userService.findByUsername(ownerUsername);

        Product product = new Product(name, price, quantity, level, category, manufacturer, owner);

        return this.productRepository.save(product);
    }

    @Override
    public Product update(Long id, String name, Double price, Integer quantity, ProductLevel level, Long categoryId, Long manufacturerId) {
        if (name == null || name.isBlank() ||
                price == null ||
                quantity == null ||
                level == null ||
                categoryId == null ||
                manufacturerId == null) {
            throw new InvalidArgumentsException();
        }

        if (price <= 0) {
            throw new InvalidArgumentsException("Price must be greater than zero.");
        }

        if (quantity < 0) {
            throw new InvalidArgumentsException("Quantity cannot be negative.");
        }

        Product product = findById(id);
        Category category = this.categoryService.findById(categoryId);
        Manufacturer manufacturer = this.manufacturerService.findById(manufacturerId);

        product.setName(name);
        product.setPrice(price);
        product.setQuantity(quantity);
        product.setLevel(level);
        product.setCategory(category);
        product.setManufacturer(manufacturer);

        return this.productRepository.save(product);
    }

    @Override
    public void delete(Long id) {
        this.productRepository.deleteById(id);
    }

    @Override
    public void toggleProductStatus(Long id) {
        Product product = findById(id);
        product.setActive(!product.isActive());
        this.productRepository.save(product);
    }

    @Override
    public List<Product> searchProducts(String text) {
        return this.productRepository.findAllByNameContainingIgnoreCase(text);
    }

    @Override
    public Page<Product> find(String name, Long categoryId, Long manufacturerId, ProductLevel level,
                              Integer pageNum, Integer pageSize) {
        // Every empty filter is "unrestricted", so it adds nothing to the WHERE clause
        Specification<Product> specification = Specification.allOf(
                filterContainsText(Product.class, "name", name),
                filterEquals(Product.class, "category.id", categoryId),
                filterEquals(Product.class, "manufacturer.id", manufacturerId),
                filterEquals(Product.class, "level", level)
        );

        // pageNum is 0-based here, the controller already subtracted 1
        return this.productRepository.findAll(
                specification,
                PageRequest.of(pageNum, pageSize, Sort.by(Sort.Direction.ASC, "name"))
        );
    }
}
