package com.seedinc.orbit.account;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Map;

import com.seedinc.orbit.account.AccountDtos.CompanyRequest;
import com.seedinc.orbit.account.AccountDtos.LoginRequest;
import com.seedinc.orbit.account.AccountDtos.LoginResponse;
import com.seedinc.orbit.account.AccountDtos.ProfileUpdate;
import com.seedinc.orbit.account.AccountDtos.RegisterRequest;
import com.seedinc.orbit.account.AccountDtos.UpdatePasswordRequest;
import com.seedinc.orbit.account.AccountDtos.UserView;
import com.seedinc.orbit.common.ApiException;
import com.seedinc.orbit.company.Company;
import com.seedinc.orbit.company.CompanyRepository;
import com.seedinc.orbit.config.OrbitProperties;
import com.seedinc.orbit.messaging.Channel;
import com.seedinc.orbit.messaging.Notifier;
import com.seedinc.orbit.messaging.TemplateRenderer;
import com.seedinc.orbit.messaging.TemplateRenderer.Rendered;
import com.seedinc.orbit.security.TokenService;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Self-service account flow: register, login, forgot username / reset password, profile. */
@Service
@Transactional
public class AccountService {

  private static final SecureRandom RANDOM = new SecureRandom();

  private final UserRepository users;
  private final PasswordResetTokenRepository resetTokens;
  private final PasswordEncoder encoder;
  private final TokenService tokens;
  private final Notifier notifier;
  private final TemplateRenderer renderer;
  private final OrbitProperties props;
  private final CompanyRepository companies;

  public AccountService(UserRepository users, PasswordResetTokenRepository resetTokens, PasswordEncoder encoder, TokenService tokens,
                        Notifier notifier, TemplateRenderer renderer, OrbitProperties props, CompanyRepository companies) {
    this.companies = companies;
    this.users = users;
    this.resetTokens = resetTokens;
    this.encoder = encoder;
    this.tokens = tokens;
    this.notifier = notifier;
    this.renderer = renderer;
    this.props = props;
  }

  /** Creates a developer account with no company yet (they create one, or an administrator links them to one). */
  public UserView register(RegisterRequest r) {
    if (!r.password().equals(r.passwordCheck())) {
      throw ApiException.badRequest("Please confirm the password");
    }
    String email = r.email().trim().toLowerCase();
    if (users.existsByEmailIgnoreCase(email)) {
      throw ApiException.conflict("An account with this e-mail already exists.");
    }
    User user = new User();
    user.setFirstName(r.firstName().trim());
    user.setLastName(r.lastName().trim());
    user.setEmail(email);
    user.setContactNumber(r.contactNumber().trim());
    user.setPasswordHash(encoder.encode(r.password()));
    user.setRole(Role.DEVELOPER);
    user.setActive(true);
    users.save(user);
    Rendered welcome = renderer.render("welcome", Map.of("firstName", user.getFirstName(), "email", email));
    notifier.send(Channel.EMAIL, email, welcome.subject(), welcome.body());
    return UserView.of(user);
  }

  @Transactional(readOnly = true)
  public LoginResponse login(LoginRequest r) {
    User user = users.findByEmailIgnoreCase(r.username().trim())
        .filter(u -> encoder.matches(r.password(), u.getPasswordHash()))
        .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Incorrect username or password."));
    if (!user.isActive()) {
      throw new ApiException(HttpStatus.FORBIDDEN, "This account is inactive. Contact your administrator.");
    }
    return new LoginResponse(tokens.issue(user), tokens.ttlSeconds(), UserView.of(user));
  }

  /**
   * "Forgot username?": e-mails the username and a one-time link to set a new password. Always succeeds, so the
   * response does not reveal which e-mail addresses have accounts.
   */
  public void resetLogin(String username) {
    users.findByEmailIgnoreCase(username.trim()).filter(User::isActive).ifPresent(user -> {
      String otp = HexFormat.of().formatHex(randomBytes(24));
      resetTokens.save(new PasswordResetToken(user, otp, LocalDateTime.now().plusMinutes(props.resetOtpTtlMinutes())));
      String link = props.resetPasswordUrl().replace("{otp}", otp);
      Rendered mail = renderer.render("password-reset",
          Map.of("firstName", user.getFirstName(), "email", user.getEmail(), "link", link, "minutes", props.resetOtpTtlMinutes()));
      notifier.send(Channel.EMAIL, user.getEmail(), mail.subject(), mail.body());
    });
  }

  public void updatePassword(String otp, UpdatePasswordRequest r) {
    if (!r.password().equals(r.passwordCheck())) {
      throw ApiException.badRequest("Please confirm the password");
    }
    PasswordResetToken token = resetTokens.findByOtp(otp)
        .filter(PasswordResetToken::isUsable)
        .orElseThrow(() -> ApiException.badRequest("This reset link is invalid or has expired. Request a new one."));
    token.getUser().setPasswordHash(encoder.encode(r.password()));
    token.markUsed();
  }

  @Transactional(readOnly = true)
  public UserView profile(long userId) {
    return UserView.of(find(userId));
  }

  public UserView updateProfile(long userId, ProfileUpdate r) {
    User user = find(userId);
    String email = r.email().trim().toLowerCase();
    if (!email.equalsIgnoreCase(user.getEmail()) && users.existsByEmailIgnoreCase(email)) {
      throw ApiException.conflict("An account with this e-mail already exists.");
    }
    user.setFirstName(r.firstName().trim());
    user.setLastName(r.lastName().trim());
    user.setEmail(email);
    user.setContactNumber(r.contactNumber().trim());
    user.setProfilePicture(r.profilePicture());
    if (r.password() != null && !r.password().isBlank()) {
      user.setPasswordHash(encoder.encode(r.password()));
    }
    return UserView.of(user);
  }

  /**
   * Self-service onboarding: a developer who is not in a company yet creates one and is linked to it. Returns a fresh
   * token, because the token carries the company the caller may work with.
   */
  public LoginResponse createOwnCompany(long userId, CompanyRequest r) {
    User user = find(userId);
    if (user.getCompany() != null) {
      throw ApiException.conflict("Your account is already linked to " + user.getCompany().getName() + ".");
    }
    Company company = new Company();
    company.setName(r.name().trim());
    company.setRegistration(r.registration() == null || r.registration().isBlank() ? null : r.registration().trim());
    user.setCompany(companies.save(company));
    return new LoginResponse(tokens.issue(user), tokens.ttlSeconds(), UserView.of(user));
  }

  private User find(long id) {
    return users.findById(id).orElseThrow(() -> ApiException.notFound("User"));
  }

  private static byte[] randomBytes(int n) {
    byte[] b = new byte[n];
    RANDOM.nextBytes(b);
    return b;
  }
}
