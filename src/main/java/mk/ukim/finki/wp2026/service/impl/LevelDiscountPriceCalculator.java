package mk.ukim.finki.wp2026.service.impl;

import mk.ukim.finki.wp2026.model.Product;
import mk.ukim.finki.wp2026.service.PriceCalculator;
import org.springframework.stereotype.Service;

import java.util.List;

// The bean name is the class name with a lowercase first letter: "levelDiscountPriceCalculator".
// That name is what @Qualifier uses to ask for this bean.
@Service
public class LevelDiscountPriceCalculator implements PriceCalculator {
    @Override
    public Double calculateTotal(List<Product> products) {
        return products.stream()
                .mapToDouble(product -> switch (product.getLevel()) {
                    case DISCOUNT -> product.getPrice() * 0.8;
                    case NORMAL, SILVER, GOLD -> product.getPrice();
                })
                .sum();
    }
}
