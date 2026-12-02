package com.seedinc.orbit.common;

import jakarta.validation.Valid;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * List / get / create / update / delete for a self-contained record (no relations to resolve), e.g. companies,
 * templates, holidays. Subclasses supply the repository, the searchable fields and how an update is applied.
 * Class-level {@code @Transactional} (inherited) so subclasses that override a method keep a transaction.
 */
@Transactional
public abstract class CrudController<E extends BaseEntity> {

  private final CrudRepository<E> repository;
  private final String label;
  private final String[] keywordFields;
  private final Sort sort;

  protected CrudController(CrudRepository<E> repository, String label, Sort sort, String... keywordFields) {
    this.repository = repository;
    this.label = label;
    this.sort = sort;
    this.keywordFields = keywordFields;
  }

  /** Copies the editable fields of an incoming record onto the stored one. */
  protected abstract void apply(E source, E target);

  /** Extra filter for list(); none by default. */
  protected Specification<E> filter() {
    return null;
  }

  /** Hook before delete, e.g. to refuse deleting system records. */
  protected void beforeDelete(E entity) {
  }

  @GetMapping
  @Transactional(readOnly = true)
  public PageResponse<E> list(@RequestParam(required = false) String keyword,
                              @RequestParam(defaultValue = "0") int page,
                              @RequestParam(defaultValue = "20") int size) {
    Specification<E> spec = Specs.<E>keyword(keyword, keywordFields).and(filter());
    return PageResponse.of(repository.findAll(spec, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), sort)));
  }

  @GetMapping("/{id}")
  @Transactional(readOnly = true)
  public E get(@PathVariable long id) {
    return find(id);
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @Transactional
  public E create(@Valid @RequestBody E body) {
    body.setId(null);
    return repository.save(body);
  }

  @PutMapping("/{id}")
  @Transactional
  public E update(@PathVariable long id, @Valid @RequestBody E body) {
    E stored = find(id);
    apply(body, stored);
    return repository.save(stored);
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Transactional
  public void delete(@PathVariable long id) {
    E stored = find(id);
    beforeDelete(stored);
    repository.delete(stored);
  }

  protected E find(long id) {
    return repository.findById(id).orElseThrow(() -> ApiException.notFound(label));
  }
}
