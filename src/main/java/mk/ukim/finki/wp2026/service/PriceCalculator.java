package mk.ukim.finki.wp2026.service;

import mk.ukim.finki.wp2026.model.Product;

import java.util.List;

// One interface, two implementations (RegularPriceCalculator and LevelDiscountPriceCalculator).
// When a constructor asks for a PriceCalculator, Spring has to know which of the two beans to inject.
public interface PriceCalculator {
    Double calculateTotal(List<Product> products);
}
