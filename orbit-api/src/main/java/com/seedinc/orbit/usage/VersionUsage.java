package com.seedinc.orbit.usage;

import java.time.LocalDateTime;

import com.seedinc.orbit.miniapp.Version;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** One download or open of a mini app version by an install of the super app. */
@Entity
@Table(name = "version_usage")
public class VersionUsage {

  public enum Kind { DOWNLOAD, OPEN }

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "version_id")
  private Version version;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private Kind kind;

  @Column(name = "install_id")
  private String installId;

  @Column(name = "created_at", nullable = false)
  private LocalDateTime createdAt = LocalDateTime.now();

  protected VersionUsage() {
  }

  public VersionUsage(Version version, Kind kind, String installId) {
    this.version = version;
    this.kind = kind;
    this.installId = installId;
  }

  public Version getVersion() {
    return version;
  }

  public Kind getKind() {
    return kind;
  }

  public String getInstallId() {
    return installId;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }
}
