package com.seedinc.orbit.miniapp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.seedinc.orbit.account.User;
import com.seedinc.orbit.account.UserRepository;
import com.seedinc.orbit.common.ApiException;
import com.seedinc.orbit.common.PageResponse;
import com.seedinc.orbit.common.Specs;
import com.seedinc.orbit.messaging.Channel;
import com.seedinc.orbit.messaging.Notifier;
import com.seedinc.orbit.messaging.TemplateRenderer;
import com.seedinc.orbit.messaging.TemplateRenderer.Rendered;
import com.seedinc.orbit.miniapp.VersionDtos.BuildView;
import com.seedinc.orbit.miniapp.VersionDtos.VersionRequest;
import com.seedinc.orbit.miniapp.VersionDtos.VersionView;
import com.seedinc.orbit.security.CurrentUser;
import com.seedinc.orbit.storage.StorageService;

import jakarta.validation.Valid;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Versions of a mini app (/versions/:id, /version/:id): create a draft, upload its package, publish it (announcing
 * it on the chosen channels), archive it, and queue builds from the repository.
 */
@RestController
@RequestMapping("/versions")
@Transactional
public class VersionController {

  private final VersionRepository versions;
  private final BuildRepository builds;
  private final MiniAppRepository apps;
  private final UserRepository users;
  private final StorageService storage;
  private final Notifier notifier;
  private final TemplateRenderer renderer;

  public VersionController(VersionRepository versions, BuildRepository builds, MiniAppRepository apps, UserRepository users,
                           StorageService storage, Notifier notifier, TemplateRenderer renderer) {
    this.versions = versions;
    this.builds = builds;
    this.apps = apps;
    this.users = users;
    this.storage = storage;
    this.notifier = notifier;
    this.renderer = renderer;
  }

  /** Versions of one mini app (newest first), or of every mini app the caller may see. */
  @GetMapping
  @Transactional(readOnly = true)
  public PageResponse<VersionView> list(@RequestParam(required = false) Long miniAppId,
                                        @RequestParam(required = false) Version.Status status,
                                        @RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "20") int size) {
    if (miniAppId != null) {
      allowedApp(miniAppId);
    }
    Long scope = CurrentUser.get().scopeCompanyId();
    var spec = Specs.<Version>refEquals("miniApp", miniAppId)
        .and(Specs.equalsIfPresent("status", status))
        .and(scope == null ? null : (root, q, cb) -> cb.equal(root.get("miniApp").get("company").get("id"), scope));
    return PageResponse.of(versions.findAll(spec, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
        Sort.by(Sort.Direction.DESC, "createdAt"))), VersionView::of);
  }

  @GetMapping("/{id}")
  @Transactional(readOnly = true)
  public VersionView get(@PathVariable long id) {
    return VersionView.of(findAllowed(id));
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public VersionView create(@Valid @RequestBody VersionRequest r) {
    MiniApp app = allowedApp(r.miniAppId());
    Version v = new Version();
    v.setMiniApp(app);
    v.setVersionNumber(versions.maxVersionNumber(app.getId()) + 1);
    apply(r, v);
    return VersionView.of(versions.save(v));
  }

  @PutMapping("/{id}")
  public VersionView update(@PathVariable long id, @Valid @RequestBody VersionRequest r) {
    Version v = findAllowed(id);
    requireDraft(v);
    apply(r, v);
    return VersionView.of(v);
  }

  /** Uploads (or replaces) the draft's .zip package. */
  @PostMapping(value = "/{id}/package", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public VersionView uploadPackage(@PathVariable long id, @RequestParam("file") MultipartFile file) {
    Version v = findAllowed(id);
    requireDraft(v);
    String stored = storage.savePackage(file);
    storage.delete("packages", v.getPackagePath());
    v.setPackagePath(stored);
    v.setPackageName(file.getOriginalFilename());
    v.setPackageSize(file.getSize());
    return VersionView.of(v);
  }

  /** Publishes the draft: it becomes downloadable, older published versions are archived, and users are told. */
  @PostMapping("/{id}/publish")
  public VersionView publish(@PathVariable long id) {
    Version v = findAllowed(id);
    requireDraft(v);
    if (v.getPackagePath() == null) {
      throw ApiException.badRequest("Upload the mini app package (or run a successful build) before publishing.");
    }
    var spec = Specs.<Version>refEquals("miniApp", v.getMiniApp().getId()).and(Specs.equalsIfPresent("status", Version.Status.PUBLISHED));
    versions.findAll(spec).forEach(old -> old.setStatus(Version.Status.ARCHIVED));
    v.setStatus(Version.Status.PUBLISHED);
    v.setPublishedAt(LocalDateTime.now());
    announce(v);
    return VersionView.of(v);
  }

  @PostMapping("/{id}/archive")
  public VersionView archive(@PathVariable long id) {
    Version v = findAllowed(id);
    v.setStatus(Version.Status.ARCHIVED);
    return VersionView.of(v);
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable long id) {
    Version v = findAllowed(id);
    requireDraft(v);
    storage.delete("packages", v.getPackagePath());
    versions.delete(v);
  }

  /** Queues a build of this version from the mini app's repository settings. */
  @PostMapping("/{id}/builds")
  @ResponseStatus(HttpStatus.CREATED)
  public BuildView queueBuild(@PathVariable long id) {
    Version v = findAllowed(id);
    requireDraft(v);
    MiniApp app = v.getMiniApp();
    if (isBlank(app.getRepositoryUrl()) || isBlank(app.getBuildCommand()) || isBlank(app.getOutputDir())) {
      throw ApiException.badRequest("Set the repository URL, build command and output directory on the mini app first.");
    }
    if (builds.existsByVersionIdAndStatusIn(id, List.of(Build.Status.QUEUED, Build.Status.RUNNING))) {
      throw ApiException.conflict("A build for this version is already queued or running.");
    }
    Build b = new Build();
    b.setVersion(v);
    b.setLog("Queued: " + app.getRepositoryUrl() + " @ " + (isBlank(app.getBranch()) ? "default branch" : app.getBranch()) + "\n");
    return BuildView.of(builds.save(b));
  }

  private void apply(VersionRequest r, Version v) {
    v.setDisplayTitle(r.displayTitle().trim());
    v.setReleaseNotes(r.releaseNotes());
    v.setMode(r.mode());
    v.setAppPush(r.appPush());
    v.setWhatsapp(r.whatsapp());
    v.setSms(r.sms());
    v.setEmail(r.email());
  }

  /** Tells the mini app company's users about a published version on each channel chosen for it. */
  private void announce(Version v) {
    MiniApp app = v.getMiniApp();
    List<User> audience = app.getCompanyId() == null ? users.findByActiveTrue() : users.findByActiveTrueAndCompanyId(app.getCompanyId());
    Rendered text = renderer.render("version-published", Map.of("miniApp", app.getName(), "version", "v" + v.getVersionNumber(),
        "title", v.getDisplayTitle(), "notes", v.getReleaseNotes() == null ? "" : v.getReleaseNotes()));
    List<Channel> channels = new ArrayList<>();
    if (v.isEmail()) {
      channels.add(Channel.EMAIL);
    }
    if (v.isSms()) {
      channels.add(Channel.SMS);
    }
    if (v.isWhatsapp()) {
      channels.add(Channel.WHATSAPP);
    }
    if (v.isAppPush()) {
      channels.add(Channel.PUSH);
    }
    for (User u : audience) {
      for (Channel c : channels) {
        notifier.send(c, c == Channel.EMAIL ? u.getEmail() : c == Channel.PUSH ? String.valueOf(u.getId()) : u.getContactNumber(),
            text.subject(), text.body());
      }
    }
  }

  Version findAllowed(long id) {
    Version v = versions.findById(id).orElseThrow(() -> ApiException.notFound("Version"));
    CurrentUser.get().requireCompany(v.getMiniApp().getCompanyId());
    return v;
  }

  private MiniApp allowedApp(long miniAppId) {
    MiniApp app = apps.findById(miniAppId).orElseThrow(() -> ApiException.notFound("Mini app"));
    CurrentUser.get().requireCompany(app.getCompanyId());
    return app;
  }

  private static void requireDraft(Version v) {
    if (v.getStatus() != Version.Status.DRAFT) {
      throw ApiException.conflict("Only draft versions can be changed. Create a new version instead.");
    }
  }

  private static boolean isBlank(String s) {
    return s == null || s.isBlank();
  }
}
