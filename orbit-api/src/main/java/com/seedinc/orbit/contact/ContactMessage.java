package com.seedinc.orbit.contact;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** An enquiry from the public Contact page. */
@Entity
@Table(name = "contact_messages")
public class ContactMessage {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private String name;

  @Column(nullable = false)
  private String email;

  private String organisation;

  @Column(nullable = false)
  private String message;

  @Column(nullable = false)
  private boolean handled;

  @Column(name = "created_at", nullable = false)
  private LocalDateTime createdAt = LocalDateTime.now();

  protected ContactMessage() {
  }

  public ContactMessage(String name, String email, String organisation, String message) {
    this.name = name;
    this.email = email;
    this.organisation = organisation;
    this.message = message;
  }

  public Long getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public String getEmail() {
    return email;
  }

  public String getOrganisation() {
    return organisation;
  }

  public String getMessage() {
    return message;
  }

  public boolean isHandled() {
    return handled;
  }

  public void setHandled(boolean handled) {
    this.handled = handled;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }
}
