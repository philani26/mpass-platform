package com.seedinc.orbit.analytics;

import java.time.LocalDateTime;

import com.seedinc.orbit.miniapp.MiniApp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** A custom analytics event a mini app reported (name, install, session, screen, JSON properties). */
@Entity
@Table(name = "events")
public class Event {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "mini_app_id")
  private MiniApp miniApp;

  @Column(nullable = false)
  private String name;

  @Column(name = "install_id", nullable = false)
  private String installId;

  @Column(name = "session_id")
  private String sessionId;

  private String screen;

  /** Free-form JSON object sent by the mini app. */
  private String properties;

  @Column(name = "occurred_at", nullable = false)
  private LocalDateTime occurredAt;

  @Column(name = "created_at", nullable = false)
  private LocalDateTime createdAt = LocalDateTime.now();

  protected Event() {
  }

  public Event(MiniApp miniApp, String name, String installId, String sessionId, String screen, String properties, LocalDateTime occurredAt) {
    this.miniApp = miniApp;
    this.name = name;
    this.installId = installId;
    this.sessionId = sessionId;
    this.screen = screen;
    this.properties = properties;
    this.occurredAt = occurredAt;
  }

  public Long getId() {
    return id;
  }

  public MiniApp getMiniApp() {
    return miniApp;
  }

  public String getName() {
    return name;
  }

  public String getInstallId() {
    return installId;
  }

  public String getSessionId() {
    return sessionId;
  }

  public String getScreen() {
    return screen;
  }

  public String getProperties() {
    return properties;
  }

  public LocalDateTime getOccurredAt() {
    return occurredAt;
  }
}
