package com.seedinc.orbit.miniapp;

import java.time.LocalDateTime;

import com.seedinc.orbit.common.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * A release of a mini app (the live site's version: display title, release notes, mode, and whether to announce it
 * by app push, WhatsApp, SMS and e-mail). Numbers count up per mini app. The package is the uploaded .zip.
 */
@Entity
@Table(name = "versions")
public class Version extends BaseEntity {

  public enum Status { DRAFT, PUBLISHED, ARCHIVED }

  public enum Mode { DEVELOPMENT, PRODUCTION }

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "mini_app_id")
  private MiniApp miniApp;

  @Column(name = "version_number", nullable = false)
  private int versionNumber;

  @Column(name = "display_title", nullable = false)
  private String displayTitle;

  @Column(name = "release_notes")
  private String releaseNotes;

  @Enumerated(EnumType.STRING)
  @Column(name = "release_mode", nullable = false)
  private Mode mode = Mode.DEVELOPMENT;

  @Column(name = "app_push", nullable = false)
  private boolean appPush;

  @Column(nullable = false)
  private boolean whatsapp;

  @Column(nullable = false)
  private boolean sms;

  @Column(nullable = false)
  private boolean email;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private Status status = Status.DRAFT;

  @Column(name = "package_name")
  private String packageName;

  @Column(name = "package_path")
  private String packagePath;

  @Column(name = "package_size")
  private Long packageSize;

  @Column(name = "published_at")
  private LocalDateTime publishedAt;

  public MiniApp getMiniApp() {
    return miniApp;
  }

  public void setMiniApp(MiniApp miniApp) {
    this.miniApp = miniApp;
  }

  public int getVersionNumber() {
    return versionNumber;
  }

  public void setVersionNumber(int versionNumber) {
    this.versionNumber = versionNumber;
  }

  public String getDisplayTitle() {
    return displayTitle;
  }

  public void setDisplayTitle(String displayTitle) {
    this.displayTitle = displayTitle;
  }

  public String getReleaseNotes() {
    return releaseNotes;
  }

  public void setReleaseNotes(String releaseNotes) {
    this.releaseNotes = releaseNotes;
  }

  public Mode getMode() {
    return mode;
  }

  public void setMode(Mode mode) {
    this.mode = mode;
  }

  public boolean isAppPush() {
    return appPush;
  }

  public void setAppPush(boolean appPush) {
    this.appPush = appPush;
  }

  public boolean isWhatsapp() {
    return whatsapp;
  }

  public void setWhatsapp(boolean whatsapp) {
    this.whatsapp = whatsapp;
  }

  public boolean isSms() {
    return sms;
  }

  public void setSms(boolean sms) {
    this.sms = sms;
  }

  public boolean isEmail() {
    return email;
  }

  public void setEmail(boolean email) {
    this.email = email;
  }

  public Status getStatus() {
    return status;
  }

  public void setStatus(Status status) {
    this.status = status;
  }

  public String getPackageName() {
    return packageName;
  }

  public void setPackageName(String packageName) {
    this.packageName = packageName;
  }

  public String getPackagePath() {
    return packagePath;
  }

  public void setPackagePath(String packagePath) {
    this.packagePath = packagePath;
  }

  public Long getPackageSize() {
    return packageSize;
  }

  public void setPackageSize(Long packageSize) {
    this.packageSize = packageSize;
  }

  public LocalDateTime getPublishedAt() {
    return publishedAt;
  }

  public void setPublishedAt(LocalDateTime publishedAt) {
    this.publishedAt = publishedAt;
  }
}
