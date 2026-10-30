package mk.ukim.finki.wp2026.model.dto;

import mk.ukim.finki.wp2026.model.enums.ProductLevel;

// Product data coming from a request: the HTML form (field names must match the input names) or a JSON body
public record ProductForm(String name, Double price, Integer quantity, ProductLevel level,
                          Long categoryId, Long manufacturerId) {
}
