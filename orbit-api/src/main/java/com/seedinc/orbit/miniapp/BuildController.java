package com.seedinc.orbit.miniapp;

import java.time.LocalDateTime;
import java.util.EnumSet;

import com.seedinc.orbit.common.ApiException;
import com.seedinc.orbit.common.PageResponse;
import com.seedinc.orbit.common.Specs;
import com.seedinc.orbit.miniapp.VersionDtos.BuildUpdate;
import com.seedinc.orbit.miniapp.VersionDtos.BuildView;
import com.seedinc.orbit.security.CurrentUser;

import jakarta.validation.Valid;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Builds. Users list and cancel them; the build agent (an administrator account) lists QUEUED builds and reports
 * status and log through PUT. A SUCCEEDED build is expected to have uploaded the package to its version.
 */
@RestController
@RequestMapping("/builds")
@Transactional
public class BuildController {

  private static final EnumSet<Build.Status> FINISHED = EnumSet.of(Build.Status.SUCCEEDED, Build.Status.FAILED, Build.Status.CANCELLED);

  private final BuildRepository builds;

  public BuildController(BuildRepository builds) {
    this.builds = builds;
  }

  @GetMapping
  @Transactional(readOnly = true)
  public PageResponse<BuildView> list(@RequestParam(required = false) Long versionId,
                                      @RequestParam(required = false) Build.Status status,
                                      @RequestParam(defaultValue = "0") int page,
                                      @RequestParam(defaultValue = "20") int size) {
    Long scope = CurrentUser.get().scopeCompanyId();
    var spec = Specs.<Build>refEquals("version", versionId)
        .and(Specs.equalsIfPresent("status", status))
        .and(scope == null ? null : (root, q, cb) -> cb.equal(root.get("version").get("miniApp").get("company").get("id"), scope));
    return PageResponse.of(builds.findAll(spec, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
        Sort.by(Sort.Direction.DESC, "createdAt"))), BuildView::of);
  }

  @GetMapping("/{id}")
  @Transactional(readOnly = true)
  public BuildView get(@PathVariable long id) {
    return BuildView.of(findAllowed(id));
  }

  @PostMapping("/{id}/cancel")
  public BuildView cancel(@PathVariable long id) {
    Build b = findAllowed(id);
    if (FINISHED.contains(b.getStatus())) {
      throw ApiException.conflict("This build has already finished.");
    }
    b.setStatus(Build.Status.CANCELLED);
    b.setFinishedAt(LocalDateTime.now());
    return BuildView.of(b);
  }

  /** Build agent callback: moves the build on and appends to its log. */
  @PutMapping("/{id}")
  @PreAuthorize("hasRole('ADMIN')")
  public BuildView update(@PathVariable long id, @Valid @RequestBody BuildUpdate r) {
    Build b = builds.findById(id).orElseThrow(() -> ApiException.notFound("Build"));
    if (FINISHED.contains(b.getStatus())) {
      throw ApiException.conflict("This build has already finished.");
    }
    if (r.status() == Build.Status.RUNNING && b.getStartedAt() == null) {
      b.setStartedAt(LocalDateTime.now());
    }
    if (FINISHED.contains(r.status())) {
      b.setFinishedAt(LocalDateTime.now());
    }
    b.setStatus(r.status());
    if (r.log() != null && !r.log().isEmpty()) {
      b.setLog((b.getLog() == null ? "" : b.getLog()) + r.log());
    }
    return BuildView.of(b);
  }

  private Build findAllowed(long id) {
    Build b = builds.findById(id).orElseThrow(() -> ApiException.notFound("Build"));
    CurrentUser.get().requireCompany(b.getVersion().getMiniApp().getCompanyId());
    return b;
  }
}
