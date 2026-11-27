package mk.ukim.finki.wp2026.service;

import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.data.jpa.domain.Specification;

import java.util.Arrays;
import java.util.Collection;

// Reusable building blocks for filters. Each method returns one condition of the WHERE clause.
// An empty filter value returns Specification.unrestricted(), which adds no condition at all.
public class FieldFilterSpecification {

    // ---------- Text ----------

    // field LIKE '%value%', case-insensitive
    public static <T> Specification<T> filterContainsText(Class<T> clazz, String field, String value) {
        if (value == null || value.isBlank()) {
            return Specification.unrestricted();
        }

        return (root, query, criteriaBuilder) -> criteriaBuilder.like(
                criteriaBuilder.lower(fieldToPath(field, root)),
                "%" + value.toLowerCase() + "%"
        );
    }

    // field1 LIKE '%value%' OR field2 LIKE '%value%' ..., case-insensitive (one search box over several fields)
    public static <T> Specification<T> filterContainsTextInAny(Class<T> clazz, String value, String... fields) {
        if (value == null || value.isBlank() || fields.length == 0) {
            return Specification.unrestricted();
        }

        String pattern = "%" + value.toLowerCase() + "%";
        return (root, query, criteriaBuilder) -> criteriaBuilder.or(
                Arrays.stream(fields)
                        .map(field -> criteriaBuilder.like(
                                criteriaBuilder.lower(FieldFilterSpecification.<T, String>fieldToPath(field, root)),
                                pattern
                        ))
                        .toArray(Predicate[]::new)
        );
    }

    // field LIKE 'value%', case-insensitive
    public static <T> Specification<T> filterStartsWith(Class<T> clazz, String field, String value) {
        if (value == null || value.isBlank()) {
            return Specification.unrestricted();
        }

        return (root, query, criteriaBuilder) -> criteriaBuilder.like(
                criteriaBuilder.lower(fieldToPath(field, root)),
                value.toLowerCase() + "%"
        );
    }

    // lower(field) = lower(value), exact match ignoring case
    public static <T> Specification<T> filterEqualsIgnoreCase(Class<T> clazz, String field, String value) {
        if (value == null || value.isBlank()) {
            return Specification.unrestricted();
        }

        return (root, query, criteriaBuilder) -> criteriaBuilder.equal(
                criteriaBuilder.lower(fieldToPath(field, root)),
                value.toLowerCase()
        );
    }

    // ---------- Equality ----------

    // field = value, for ids, enums, booleans...
    public static <T, V> Specification<T> filterEquals(Class<T> clazz, String field, V value) {
        if (value == null) {
            return Specification.unrestricted();
        }

        return (root, query, criteriaBuilder) -> criteriaBuilder.equal(fieldToPath(field, root), value);
    }

    // field <> value
    public static <T, V> Specification<T> filterNotEquals(Class<T> clazz, String field, V value) {
        if (value == null) {
            return Specification.unrestricted();
        }

        return (root, query, criteriaBuilder) -> criteriaBuilder.notEqual(fieldToPath(field, root), value);
    }

    // field IN (v1, v2, ...), e.g. several selected categories
    public static <T, V> Specification<T> filterIn(Class<T> clazz, String field, Collection<V> values) {
        if (values == null || values.isEmpty()) {
            return Specification.unrestricted();
        }

        return (root, query, criteriaBuilder) -> fieldToPath(field, root).in(values);
    }

    // NOT (field IN (v1, v2, ...))
    public static <T, V> Specification<T> filterNotIn(Class<T> clazz, String field, Collection<V> values) {
        if (values == null || values.isEmpty()) {
            return Specification.unrestricted();
        }

        return (root, query, criteriaBuilder) -> criteriaBuilder.not(fieldToPath(field, root).in(values));
    }

    // ---------- Ranges ----------

    // field >= value, e.g. minimum price
    public static <T, V extends Comparable<? super V>> Specification<T> greaterThanOrEqual(Class<T> clazz, String field, V value) {
        if (value == null) {
            return Specification.unrestricted();
        }

        return (root, query, criteriaBuilder) -> criteriaBuilder.greaterThanOrEqualTo(fieldToPath(field, root), value);
    }

    // field <= value, e.g. maximum price
    public static <T, V extends Comparable<? super V>> Specification<T> lessThanOrEqual(Class<T> clazz, String field, V value) {
        if (value == null) {
            return Specification.unrestricted();
        }

        return (root, query, criteriaBuilder) -> criteriaBuilder.lessThanOrEqualTo(fieldToPath(field, root), value);
    }

    // field BETWEEN from AND to; with only one bound it behaves like >= or <=
    public static <T, V extends Comparable<? super V>> Specification<T> filterBetween(Class<T> clazz, String field, V from, V to) {
        if (from == null) {
            return lessThanOrEqual(clazz, field, to);
        }
        if (to == null) {
            return greaterThanOrEqual(clazz, field, from);
        }

        return (root, query, criteriaBuilder) -> criteriaBuilder.between(fieldToPath(field, root), from, to);
    }

    // ---------- Null checks ----------

    // field IS NULL, e.g. products without a manufacturer
    public static <T> Specification<T> filterIsNull(Class<T> clazz, String field) {
        return (root, query, criteriaBuilder) -> criteriaBuilder.isNull(fieldToPath(field, root));
    }

    // field IS NOT NULL
    public static <T> Specification<T> filterIsNotNull(Class<T> clazz, String field) {
        return (root, query, criteriaBuilder) -> criteriaBuilder.isNotNull(fieldToPath(field, root));
    }

    // "category.id" -> root.get("category").get("id")
    private static <T, X> Path<X> fieldToPath(String field, Root<T> root) {
        Path<?> path = root;
        for (String part : field.split("\\.")) {
            path = path.get(part);
        }
        @SuppressWarnings("unchecked")
        Path<X> result = (Path<X>) path;
        return result;
    }
}
