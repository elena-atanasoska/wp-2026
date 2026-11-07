package mk.ukim.finki.wp2026.service.impl;

import mk.ukim.finki.wp2026.model.Product;
import mk.ukim.finki.wp2026.service.PriceCalculator;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import java.util.List;

// @Primary: the default PriceCalculator.
// Spring injects this bean wherever a PriceCalculator is needed and no @Qualifier asks for another one.
@Service
@Primary
public class RegularPriceCalculator implements PriceCalculator {
    @Override
    public Double calculateTotal(List<Product> products) {
        return products.stream()
                .mapToDouble(Product::getPrice)
                .sum();
    }
}
