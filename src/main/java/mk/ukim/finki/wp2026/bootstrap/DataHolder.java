package mk.ukim.finki.wp2026.bootstrap;

import jakarta.annotation.PostConstruct;
import lombok.AllArgsConstructor;
import mk.ukim.finki.wp2026.model.Category;
import mk.ukim.finki.wp2026.model.Manufacturer;
import mk.ukim.finki.wp2026.model.Product;
import mk.ukim.finki.wp2026.model.User;
import mk.ukim.finki.wp2026.model.enums.ProductLevel;
import mk.ukim.finki.wp2026.repository.CategoryRepository;
import mk.ukim.finki.wp2026.repository.ManufacturerRepository;
import mk.ukim.finki.wp2026.repository.ProductRepository;
import mk.ukim.finki.wp2026.repository.UserRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("dev")
@AllArgsConstructor
public class DataHolder {
    private final CategoryRepository categoryRepository;
    private final ManufacturerRepository manufacturerRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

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

        if (this.productRepository.count() == 0) {
            Category clothes = this.categoryRepository.findByName("Clothes").orElseThrow();
            Manufacturer nike = this.manufacturerRepository.findByName("Nike").orElseThrow();

            this.productRepository.save(new Product("Sneakers 1", 4300.00, 5, ProductLevel.NORMAL, clothes, nike));
            this.productRepository.save(new Product("Sneakers 2", 6300.00, 5, ProductLevel.SILVER, clothes, nike));
            this.productRepository.save(new Product("Sneakers 3", 2500.00, 10, ProductLevel.DISCOUNT, clothes, nike));
        }

        if (this.userRepository.count() == 0) {
            this.userRepository.save(new User("elena.atanasoska", "ea", "Elena", "Atanasoska"));
            this.userRepository.save(new User("darko.sasanski", "ds", "Darko", "Sasanski"));
            this.userRepository.save(new User("bojana.marojevikj", "bm", "Bojana", "Marojevikj"));
            this.userRepository.save(new User("admin", "admin", "Admin", "Admin"));
        }
    }
}
