package com.seedinc.orbit.account;

import java.time.LocalDateTime;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Request and response bodies of the account and user endpoints. */
public final class AccountDtos {

  /** At least 8 characters with an upper-case letter, a lower-case letter and a digit. */
  public static final String PASSWORD_RULE = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{8,100}$";
  public static final String PASSWORD_MESSAGE = "Use at least 8 characters with an upper-case letter, a lower-case letter and a number";
  public static final String PHONE_RULE = "^\\+?[0-9 ]{9,20}$";

  private AccountDtos() {
  }

  public record RegisterRequest(
      @NotBlank(message = "First name is required") @Size(max = 80) String firstName,
      @NotBlank(message = "Surname is required") @Size(max = 80) String lastName,
      @NotBlank(message = "Email is required") @Email(message = "Enter a valid e-mail address") @Size(max = 160) String email,
      @NotBlank(message = "Contact number is required") @Pattern(regexp = PHONE_RULE, message = "Enter a valid contact number") String contactNumber,
      @NotBlank(message = "Password is required") @Pattern(regexp = PASSWORD_RULE, message = PASSWORD_MESSAGE) String password,
      @NotBlank(message = "Confirm Password is required") String passwordCheck) {
  }

  public record LoginRequest(@NotBlank(message = "Username is required") String username,
                             @NotBlank(message = "Password is required") String password) {
  }

  public record LoginResponse(String token, long expiresIn, UserView user) {
  }

  /** Self-service: the company a developer creates for themselves. */
  public record CompanyRequest(@NotBlank(message = "Company name is required") @Size(max = 160) String name,
                               @Size(max = 60) String registration) {
  }

  public record ResetLoginRequest(@NotBlank(message = "Username is required") String username) {
  }

  public record UpdatePasswordRequest(
      @NotBlank(message = "Password is required") @Pattern(regexp = PASSWORD_RULE, message = PASSWORD_MESSAGE) String password,
      @NotBlank(message = "Confirm Password is required") String passwordCheck) {
  }

  /** Profile edit by the signed-in user; password is optional (blank keeps the current one). */
  public record ProfileUpdate(
      @NotBlank(message = "First name is required") @Size(max = 80) String firstName,
      @NotBlank(message = "Surname is required") @Size(max = 80) String lastName,
      @NotBlank(message = "Email is required") @Email(message = "Enter a valid e-mail address") String email,
      @NotBlank(message = "Contact number is required") @Pattern(regexp = PHONE_RULE, message = "Enter a valid contact number") String contactNumber,
      @Size(max = 400) String profilePicture,
      @Pattern(regexp = "^$|" + PASSWORD_RULE, message = PASSWORD_MESSAGE) String password) {
  }

  /** Administrator create/edit of a user; password is required on create, optional on edit. */
  public record UserRequest(
      @NotBlank(message = "First name is required") @Size(max = 80) String firstName,
      @NotBlank(message = "Surname is required") @Size(max = 80) String lastName,
      @NotBlank(message = "Email is required") @Email(message = "Enter a valid e-mail address") String email,
      @NotBlank(message = "Contact number is required") @Pattern(regexp = PHONE_RULE, message = "Enter a valid contact number") String contactNumber,
      @NotNull(message = "Role is required") Role role,
      Long companyId,
      boolean active,
      @Size(max = 400) String profilePicture,
      @Pattern(regexp = "^$|" + PASSWORD_RULE, message = PASSWORD_MESSAGE) String password) {
  }

  public record UserView(long id, String firstName, String lastName, String email, String contactNumber, Role role,
                         String profilePicture, Long companyId, String companyName, boolean active, LocalDateTime createdAt) {

    public static UserView of(User u) {
      return new UserView(u.getId(), u.getFirstName(), u.getLastName(), u.getEmail(), u.getContactNumber(), u.getRole(),
          u.getProfilePicture(), u.getCompany() == null ? null : u.getCompany().getId(),
          u.getCompany() == null ? null : u.getCompany().getName(), u.isActive(), u.getCreatedAt());
    }
  }
}
