package com.seedinc.orbit.miniapp;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Request and response bodies for mini apps. */
public final class MiniAppDtos {

  private MiniAppDtos() {
  }

  /**
   * Create/edit. {@code accessToken}: a new value replaces the stored token, blank keeps it, and
   * {@code clearAccessToken} removes it (as on the live site's form).
   */
  public record MiniAppRequest(
      @NotBlank(message = "Name is required") @Size(max = 120) String name,
      @Size(max = 1000) String description,
      @Size(max = 400) String logo,
      @Size(max = 30) String contactNumber,
      Long companyId,
      @Size(max = 400) String repositoryUrl,
      @Size(max = 120) String branch,
      @Size(max = 200) String installCommand,
      @Size(max = 200) String buildCommand,
      @Size(max = 200) String outputDir,
      @Size(max = 400) String accessToken,
      boolean clearAccessToken) {
  }

  /** What the API returns: the access token itself is never sent back, only whether one is set. */
  public record MiniAppView(long id, String name, String description, String logo, String contactNumber, Long companyId,
                            String companyName, String repositoryUrl, String branch, String installCommand, String buildCommand,
                            String outputDir, boolean hasAccessToken, String apiKey, Integer latestVersion,
                            LocalDateTime createdAt, LocalDateTime updatedAt) {

    public static MiniAppView of(MiniApp a, Integer latestVersion) {
      return new MiniAppView(a.getId(), a.getName(), a.getDescription(), a.getLogo(), a.getContactNumber(), a.getCompanyId(),
          a.getCompany() == null ? null : a.getCompany().getName(), a.getRepositoryUrl(), a.getBranch(), a.getInstallCommand(),
          a.getBuildCommand(), a.getOutputDir(), a.getAccessToken() != null && !a.getAccessToken().isBlank(), a.getApiKey(),
          latestVersion, a.getCreatedAt(), a.getUpdatedAt());
    }
  }
}
