package com.seedinc.orbit.common;

import java.util.List;
import java.util.function.Function;

import org.springframework.data.domain.Page;

/** A page of results; {@code page} is 0-based. */
public record PageResponse<T>(List<T> content, long totalElements, int totalPages, int page, int size) {

  public static <E, T> PageResponse<T> of(Page<E> page, Function<E, T> mapper) {
    return new PageResponse<>(page.getContent().stream().map(mapper).toList(), page.getTotalElements(), page.getTotalPages(),
        page.getNumber(), page.getSize());
  }

  public static <T> PageResponse<T> of(Page<T> page) {
    return of(page, Function.identity());
  }
}
