package com.seedinc.orbit.company;

import com.seedinc.orbit.common.CrudController;
import com.seedinc.orbit.common.PageResponse;
import com.seedinc.orbit.security.CurrentUser;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Companies: administrators manage all; a developer can read only their own company. */
@RestController
@RequestMapping("/companies")
public class CompanyController extends CrudController<Company> {

  public CompanyController(CompanyRepository repository) {
    super(repository, "Company", Sort.by("name"), "name", "registration");
  }

  @Override
  protected void apply(Company source, Company target) {
    target.setName(source.getName());
    target.setRegistration(source.getRegistration());
    target.setLogo(source.getLogo());
  }

  @Override
  protected Specification<Company> filter() {
    Long scope = CurrentUser.get().scopeCompanyId();
    return scope == null ? null : (root, query, cb) -> cb.equal(root.get("id"), scope);
  }

  @Override
  @GetMapping
  public PageResponse<Company> list(@RequestParam(required = false) String keyword,
                                    @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "20") int size) {
    return super.list(keyword, page, size);
  }

  @Override
  @GetMapping("/{id}")
  public Company get(@PathVariable long id) {
    CurrentUser.get().requireCompany(id);
    return super.get(id);
  }

  @Override
  @PreAuthorize("hasRole('ADMIN')")
  public Company create(Company body) {
    return super.create(body);
  }

  @Override
  @PreAuthorize("hasRole('ADMIN')")
  public Company update(long id, Company body) {
    return super.update(id, body);
  }

  @Override
  @PreAuthorize("hasRole('ADMIN')")
  public void delete(long id) {
    super.delete(id);
  }
}
