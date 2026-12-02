package com.seedinc.orbit.miniapp;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public, read-only view of the live catalogue for the website: mini apps that have a published version, and the
 * latest release. No usage figures or company details are exposed.
 */
@RestController
@RequestMapping("/public")
@Transactional(readOnly = true)
public class PublicCatalogueController {

  public record CatalogueApp(long id, String name, String logo) {
  }

  public record LatestRelease(String miniApp, int versionNumber, String title, LocalDateTime publishedAt) {
  }

  public record Catalogue(List<CatalogueApp> miniApps, LatestRelease latestRelease) {
  }

  private final VersionRepository versions;

  public PublicCatalogueController(VersionRepository versions) {
    this.versions = versions;
  }

  @GetMapping("/catalogue")
  public Catalogue catalogue() {
    List<Version> published = versions.findAll((root, q, cb) -> cb.equal(root.get("status"), Version.Status.PUBLISHED),
        PageRequest.of(0, 50, Sort.by(Sort.Direction.DESC, "publishedAt"))).getContent();
    List<CatalogueApp> apps = published.stream()
        .map(Version::getMiniApp)
        .distinct()
        .map(a -> new CatalogueApp(a.getId(), a.getName(), a.getLogo()))
        .toList();
    LatestRelease latest = published.isEmpty() ? null : toRelease(published.get(0));
    return new Catalogue(apps, latest);
  }

  private static LatestRelease toRelease(Version v) {
    return new LatestRelease(v.getMiniApp().getName(), v.getVersionNumber(), v.getDisplayTitle(), v.getPublishedAt());
  }
}
