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
 * A request to build a version from the mini app's repository (clone branch, run install and build commands, zip the
 * output dir). The API queues builds; a build agent picks up QUEUED builds and reports progress through
 * {@code PUT /builds/{id}} (see README: "Build agent").
 */
@Entity
@Table(name = "builds")
public class Build extends BaseEntity {

  public enum Status { QUEUED, RUNNING, SUCCEEDED, FAILED, CANCELLED }

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "version_id")
  private Version version;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private Status status = Status.QUEUED;

  @Column(name = "build_log")
  private String log;

  @Column(name = "started_at")
  private LocalDateTime startedAt;

  @Column(name = "finished_at")
  private LocalDateTime finishedAt;

  public Version getVersion() {
    return version;
  }

  public void setVersion(Version version) {
    this.version = version;
  }

  public Status getStatus() {
    return status;
  }

  public void setStatus(Status status) {
    this.status = status;
  }

  public String getLog() {
    return log;
  }

  public void setLog(String log) {
    this.log = log;
  }

  public LocalDateTime getStartedAt() {
    return startedAt;
  }

  public void setStartedAt(LocalDateTime startedAt) {
    this.startedAt = startedAt;
  }

  public LocalDateTime getFinishedAt() {
    return finishedAt;
  }

  public void setFinishedAt(LocalDateTime finishedAt) {
    this.finishedAt = finishedAt;
  }
}
