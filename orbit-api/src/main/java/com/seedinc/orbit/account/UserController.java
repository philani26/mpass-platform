package com.seedinc.orbit.account;

import com.seedinc.orbit.account.AccountDtos.UserRequest;
import com.seedinc.orbit.account.AccountDtos.UserView;
import com.seedinc.orbit.common.ApiException;
import com.seedinc.orbit.common.PageResponse;
import com.seedinc.orbit.common.Specs;
import com.seedinc.orbit.company.CompanyRepository;
import com.seedinc.orbit.security.CurrentUser;

import jakarta.validation.Valid;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** User management (/users, /user/:id on the live site): administrators only. */
@RestController
@RequestMapping("/users")
@PreAuthorize("hasRole('ADMIN')")
@Transactional
public class UserController {

  private final UserRepository users;
  private final CompanyRepository companies;
  private final PasswordEncoder encoder;

  public UserController(UserRepository users, CompanyRepository companies, PasswordEncoder encoder) {
    this.users = users;
    this.companies = companies;
    this.encoder = encoder;
  }

  @GetMapping
  @Transactional(readOnly = true)
  public PageResponse<UserView> list(@RequestParam(required = false) String keyword,
                                     @RequestParam(required = false) Long companyId,
                                     @RequestParam(defaultValue = "0") int page,
                                     @RequestParam(defaultValue = "20") int size) {
    var spec = Specs.<User>keyword(keyword, "firstName", "lastName", "email", "contactNumber")
        .and(Specs.refEquals("company", companyId));
    return PageResponse.of(users.findAll(spec, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
        Sort.by("firstName", "lastName"))), UserView::of);
  }

  @GetMapping("/{id}")
  @Transactional(readOnly = true)
  public UserView get(@PathVariable long id) {
    return UserView.of(find(id));
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public UserView create(@Valid @RequestBody UserRequest r) {
    if (r.password() == null || r.password().isBlank()) {
      throw ApiException.badRequest("A password is required for a new user.");
    }
    if (users.existsByEmailIgnoreCase(r.email().trim())) {
      throw ApiException.conflict("An account with this e-mail already exists.");
    }
    User user = new User();
    apply(r, user);
    return UserView.of(users.save(user));
  }

  @PutMapping("/{id}")
  public UserView update(@PathVariable long id, @Valid @RequestBody UserRequest r) {
    User user = find(id);
    String email = r.email().trim().toLowerCase();
    if (!email.equalsIgnoreCase(user.getEmail()) && users.existsByEmailIgnoreCase(email)) {
      throw ApiException.conflict("An account with this e-mail already exists.");
    }
    if (user.getId() == CurrentUser.get().id() && (!r.active() || r.role() != Role.ADMIN)) {
      throw ApiException.badRequest("You cannot deactivate or demote your own account.");
    }
    apply(r, user);
    return UserView.of(user);
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable long id) {
    if (id == CurrentUser.get().id()) {
      throw ApiException.badRequest("You cannot delete your own account.");
    }
    users.delete(find(id));
  }

  private void apply(UserRequest r, User user) {
    user.setFirstName(r.firstName().trim());
    user.setLastName(r.lastName().trim());
    user.setEmail(r.email().trim().toLowerCase());
    user.setContactNumber(r.contactNumber().trim());
    user.setRole(r.role());
    user.setActive(r.active());
    user.setProfilePicture(r.profilePicture());
    user.setCompany(r.companyId() == null ? null : companies.findById(r.companyId()).orElseThrow(() -> ApiException.notFound("Company")));
    if (r.password() != null && !r.password().isBlank()) {
      user.setPasswordHash(encoder.encode(r.password()));
    }
  }

  private User find(long id) {
    return users.findById(id).orElseThrow(() -> ApiException.notFound("User"));
  }
}
