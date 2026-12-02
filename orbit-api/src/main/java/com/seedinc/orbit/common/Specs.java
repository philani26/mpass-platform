package com.seedinc.orbit.common;

import java.util.Arrays;
import java.util.Locale;

import jakarta.persistence.criteria.Predicate;

import org.springframework.data.jpa.domain.Specification;

/** Small reusable JPA specifications for list screens. */
public final class Specs {

  private Specs() {
  }

  /** Case-insensitive "contains" over the given string attributes (OR); matches everything when the keyword is blank. */
  public static <T> Specification<T> keyword(String keyword, String... attributes) {
    return (root, query, cb) -> {
      if (keyword == null || keyword.isBlank()) {
        return cb.conjunction();
      }
      String like = "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";
      Predicate[] any = Arrays.stream(attributes).map(a -> cb.like(cb.lower(root.get(a)), like)).toArray(Predicate[]::new);
      return cb.or(any);
    };
  }

  /** {@code path.id = id} for a many-to-one attribute; matches everything when id is null. */
  public static <T> Specification<T> refEquals(String attribute, Long id) {
    return (root, query, cb) -> id == null ? cb.conjunction() : cb.equal(root.get(attribute).get("id"), id);
  }

  /** {@code attribute = value}; matches everything when value is null or blank. */
  public static <T> Specification<T> equalsIfPresent(String attribute, Object value) {
    return (root, query, cb) -> value == null || (value instanceof String s && s.isBlank()) ? cb.conjunction() : cb.equal(root.get(attribute), value);
  }
}
