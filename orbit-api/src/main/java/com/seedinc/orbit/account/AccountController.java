package com.seedinc.orbit.account;

import com.seedinc.orbit.account.AccountDtos.CompanyRequest;
import com.seedinc.orbit.account.AccountDtos.LoginRequest;
import com.seedinc.orbit.account.AccountDtos.LoginResponse;
import com.seedinc.orbit.account.AccountDtos.ProfileUpdate;
import com.seedinc.orbit.account.AccountDtos.RegisterRequest;
import com.seedinc.orbit.account.AccountDtos.ResetLoginRequest;
import com.seedinc.orbit.account.AccountDtos.UpdatePasswordRequest;
import com.seedinc.orbit.account.AccountDtos.UserView;
import com.seedinc.orbit.security.CurrentUser;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The account flow of the live site: /register, /login, /reset-login, /update-password/:otp, /profile. */
@RestController
@RequestMapping("/users")
public class AccountController {

  private final AccountService accounts;

  public AccountController(AccountService accounts) {
    this.accounts = accounts;
  }

  @PostMapping("/register")
  @ResponseStatus(HttpStatus.CREATED)
  public UserView register(@Valid @RequestBody RegisterRequest request) {
    return accounts.register(request);
  }

  @PostMapping("/login")
  public LoginResponse login(@Valid @RequestBody LoginRequest request) {
    return accounts.login(request);
  }

  @PostMapping("/reset-login")
  @ResponseStatus(HttpStatus.ACCEPTED)
  public void resetLogin(@Valid @RequestBody ResetLoginRequest request) {
    accounts.resetLogin(request.username());
  }

  @PostMapping("/update-password/{otp}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void updatePassword(@PathVariable String otp, @Valid @RequestBody UpdatePasswordRequest request) {
    accounts.updatePassword(otp, request);
  }

  @GetMapping("/profile")
  public UserView profile() {
    return accounts.profile(CurrentUser.get().id());
  }

  @PutMapping("/profile")
  public UserView updateProfile(@Valid @RequestBody ProfileUpdate request) {
    return accounts.updateProfile(CurrentUser.get().id(), request);
  }

  /** A developer without a company creates one and is linked to it; returns a fresh token. */
  @PostMapping("/profile/company")
  @ResponseStatus(HttpStatus.CREATED)
  public LoginResponse createOwnCompany(@Valid @RequestBody CompanyRequest request) {
    return accounts.createOwnCompany(CurrentUser.get().id(), request);
  }
}
