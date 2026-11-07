package mk.ukim.finki.wp2026.bootstrap;

import jakarta.annotation.PostConstruct;
import lombok.AllArgsConstructor;
import mk.ukim.finki.wp2026.model.Category;
import mk.ukim.finki.wp2026.model.Manufacturer;
import mk.ukim.finki.wp2026.model.Product;
import mk.ukim.finki.wp2026.model.ShoppingCart;
import mk.ukim.finki.wp2026.model.User;
import mk.ukim.finki.wp2026.model.enums.ProductLevel;
import mk.ukim.finki.wp2026.repository.CategoryRepository;
import mk.ukim.finki.wp2026.repository.ManufacturerRepository;
import mk.ukim.finki.wp2026.repository.ProductRepository;
import mk.ukim.finki.wp2026.repository.UserRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

// In-memory data holder
@Component
@AllArgsConstructor
public class DataHolder {
    public static List<Category> categories = null;
    public static List<Manufacturer> manufacturers = null;
    public static List<Product> products = null;
    public static List<User> users = null;
    public static List<ShoppingCart> shoppingCarts = null;

    private final CategoryRepository categoryRepository;
    private final ManufacturerRepository manufacturerRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    // On application startup, initialize the in-memory lists with predefined data
    // On each startup, the lists will be initialized with the same values and the previous values will be lost
    @PostConstruct
    public void init() {
        categories = new ArrayList<>();
        manufacturers = new ArrayList<>();
        products = new ArrayList<>();
        users = new ArrayList<>();
        shoppingCarts = new ArrayList<>();

        this.categoryRepository.save(new Category("Movies", "Movies Category"));
        this.categoryRepository.save(new Category("Books", "Books Category"));
        Category clothes = this.categoryRepository.save(new Category("Clothes", "Clothes Category"));

        this.manufacturerRepository.save(new Manufacturer("Mango", "Spain"));
        Manufacturer nike = this.manufacturerRepository.save(new Manufacturer("Nike", "USA"));
        this.manufacturerRepository.save(new Manufacturer("Amazon", "USA"));

        this.productRepository.save(new Product("Sneakers 1", 4300.00, 5, ProductLevel.NORMAL, clothes, nike));
        this.productRepository.save(new Product("Sneakers 2", 6300.00, 5, ProductLevel.SILVER, clothes, nike));
        this.productRepository.save(new Product("Sneakers 3", 2500.00, 10, ProductLevel.DISCOUNT, clothes, nike));

        this.userRepository.save(new User("elena.atanasoska", "ea", "Elena", "Atanasoska"));
        this.userRepository.save(new User("darko.sasanski", "ds", "Darko", "Sasanski"));
        this.userRepository.save(new User("bojana.marojevikj", "bm", "Bojana", "Marojevikj"));
    }
}
