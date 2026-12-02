package com.seedinc.orbit.miniapp;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Request and response bodies for versions and builds. */
public final class VersionDtos {

  private VersionDtos() {
  }

  public record VersionRequest(
      @NotNull(message = "Mini app is required") Long miniAppId,
      @NotBlank(message = "Display title is required") @Size(max = 160) String displayTitle,
      @Size(max = 4000) String releaseNotes,
      @NotNull(message = "Mode is required") Version.Mode mode,
      boolean appPush,
      boolean whatsapp,
      boolean sms,
      boolean email) {
  }

  public record VersionView(long id, long miniAppId, String miniAppName, int versionNumber, String displayTitle, String releaseNotes,
                            Version.Mode mode, boolean appPush, boolean whatsapp, boolean sms, boolean email, Version.Status status,
                            String packageName, Long packageSize, String downloadUrl, LocalDateTime publishedAt,
                            LocalDateTime createdAt) {

    public static VersionView of(Version v) {
      return new VersionView(v.getId(), v.getMiniApp().getId(), v.getMiniApp().getName(), v.getVersionNumber(), v.getDisplayTitle(),
          v.getReleaseNotes(), v.getMode(), v.isAppPush(), v.isWhatsapp(), v.isSms(), v.isEmail(), v.getStatus(), v.getPackageName(),
          v.getPackageSize(), v.getPackagePath() == null ? null : "downloads/" + v.getId(), v.getPublishedAt(), v.getCreatedAt());
    }
  }

  /** Build agent report: new status and (appended) log text. */
  public record BuildUpdate(@NotNull(message = "Status is required") Build.Status status, @Size(max = 200_000) String log) {
  }

  public record BuildView(long id, long versionId, int versionNumber, String miniAppName, Build.Status status, String log,
                          LocalDateTime startedAt, LocalDateTime finishedAt, LocalDateTime createdAt) {

    public static BuildView of(Build b) {
      return new BuildView(b.getId(), b.getVersion().getId(), b.getVersion().getVersionNumber(), b.getVersion().getMiniApp().getName(),
          b.getStatus(), b.getLog(), b.getStartedAt(), b.getFinishedAt(), b.getCreatedAt());
    }
  }
}
