package mk.ukim.finki.wp2026.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import lombok.Data;
import lombok.NoArgsConstructor;
import mk.ukim.finki.wp2026.model.enums.ProductLevel;
import org.hibernate.annotations.ColumnDefault;

@Data
@NoArgsConstructor
@Entity
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    private Double price;

    private Integer quantity;

    @Enumerated(EnumType.STRING)
    private ProductLevel level;

    @ManyToOne
    private Category category;

    @ManyToOne
    private Manufacturer manufacturer;

    // The user who added the product. A SELLER can change only their own products.
    @ManyToOne
    private User owner;

    // Soft delete: an inactive product stays in the database, but can't be added to a cart.
    // @ColumnDefault lets "update" add the column to a table that already has rows (prod).
    @ColumnDefault("true")
    private boolean active = true;

    public Product(String name, Double price, Integer quantity, ProductLevel level, Category category, Manufacturer manufacturer) {
        this.name = name;
        this.price = price;
        this.quantity = quantity;
        this.level = level;
        this.category = category;
        this.manufacturer = manufacturer;
    }

    public Product(String name, Double price, Integer quantity, ProductLevel level, Category category, Manufacturer manufacturer, User owner) {
        this(name, price, quantity, level, category, manufacturer);
        this.owner = owner;
    }
}
