package mk.ukim.finki.wp2026.model;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data // Generates getters, setters, toString, equals, and hashCode methods
@AllArgsConstructor
public class Category {
    private String name;
    private String description;
}
