package com.seedinc.orbit.account;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** A one-time code e-mailed by "Forgot username?"; it opens /update-password/{otp} once, before it expires. */
@Entity
@Table(name = "password_reset_tokens")
public class PasswordResetToken {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "user_id")
  private User user;

  @Column(nullable = false, unique = true)
  private String otp;

  @Column(name = "expires_at", nullable = false)
  private LocalDateTime expiresAt;

  @Column(name = "used_at")
  private LocalDateTime usedAt;

  @Column(name = "created_at", nullable = false)
  private LocalDateTime createdAt = LocalDateTime.now();

  protected PasswordResetToken() {
  }

  public PasswordResetToken(User user, String otp, LocalDateTime expiresAt) {
    this.user = user;
    this.otp = otp;
    this.expiresAt = expiresAt;
  }

  public boolean isUsable() {
    return usedAt == null && LocalDateTime.now().isBefore(expiresAt);
  }

  public void markUsed() {
    usedAt = LocalDateTime.now();
  }

  public User getUser() {
    return user;
  }

  public String getOtp() {
    return otp;
  }
}
