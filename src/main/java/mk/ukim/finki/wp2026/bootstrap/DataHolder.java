package mk.ukim.finki.wp2026.bootstrap;

import jakarta.annotation.PostConstruct;
import lombok.AllArgsConstructor;
import mk.ukim.finki.wp2026.model.Category;
import mk.ukim.finki.wp2026.model.Manufacturer;
import mk.ukim.finki.wp2026.model.Product;
import mk.ukim.finki.wp2026.model.User;
import mk.ukim.finki.wp2026.model.enums.ProductLevel;
import mk.ukim.finki.wp2026.model.enums.Role;
import mk.ukim.finki.wp2026.repository.CategoryRepository;
import mk.ukim.finki.wp2026.repository.ManufacturerRepository;
import mk.ukim.finki.wp2026.repository.ProductRepository;
import mk.ukim.finki.wp2026.repository.UserRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Profile("dev")
@AllArgsConstructor
public class DataHolder {
    private final CategoryRepository categoryRepository;
    private final ManufacturerRepository manufacturerRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @PostConstruct
    public void init() {
        if (this.categoryRepository.count() == 0) {
            this.categoryRepository.save(new Category("Movies", "Movies Category"));
            this.categoryRepository.save(new Category("Books", "Books Category"));
            this.categoryRepository.save(new Category("Clothes", "Clothes Category"));
        }

        if (this.manufacturerRepository.count() == 0) {
            this.manufacturerRepository.save(new Manufacturer("Mango", "Spain"));
            this.manufacturerRepository.save(new Manufacturer("Nike", "USA"));
            this.manufacturerRepository.save(new Manufacturer("Amazon", "USA"));
        }

        // The passwords are stored as BCrypt hashes. These are the users who can log in.
        // The users come before the products, because a product has an owner.
        if (this.userRepository.count() == 0) {
            this.userRepository.save(new User("elena.atanasoska", this.passwordEncoder.encode("ea"), "Elena", "Atanasoska", Role.ROLE_USER));
            this.userRepository.save(new User("darko.sasanski", this.passwordEncoder.encode("ds"), "Darko", "Sasanski", Role.ROLE_USER));
            this.userRepository.save(new User("bojana.marojevikj", this.passwordEncoder.encode("bm"), "Bojana", "Marojevikj", Role.ROLE_USER));
            this.userRepository.save(new User("seller1", this.passwordEncoder.encode("seller1"), "Seller", "One", Role.ROLE_SELLER));
            this.userRepository.save(new User("seller2", this.passwordEncoder.encode("seller2"), "Seller", "Two", Role.ROLE_SELLER));
            this.userRepository.save(new User("admin", this.passwordEncoder.encode("admin"), "Admin", "Admin", Role.ROLE_ADMIN));
        }

        if (this.productRepository.count() == 0) {
            Category clothes = this.categoryRepository.findByName("Clothes").orElseThrow();
            Manufacturer nike = this.manufacturerRepository.findByName("Nike").orElseThrow();
            User seller1 = this.userRepository.findById("seller1").orElseThrow();
            User seller2 = this.userRepository.findById("seller2").orElseThrow();

            this.productRepository.save(new Product("Sneakers 1", 4300.00, 5, ProductLevel.NORMAL, clothes, nike, seller1));
            this.productRepository.save(new Product("Sneakers 2", 6300.00, 5, ProductLevel.SILVER, clothes, nike, seller1));
            this.productRepository.save(new Product("Sneakers 3", 2500.00, 10, ProductLevel.DISCOUNT, clothes, nike, seller2));
        }
    }
}
