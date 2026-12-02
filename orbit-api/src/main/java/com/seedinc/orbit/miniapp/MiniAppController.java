package com.seedinc.orbit.miniapp;

import java.security.SecureRandom;
import java.util.HexFormat;

import com.seedinc.orbit.common.ApiException;
import com.seedinc.orbit.common.PageResponse;
import com.seedinc.orbit.common.Specs;
import com.seedinc.orbit.company.CompanyRepository;
import com.seedinc.orbit.miniapp.MiniAppDtos.MiniAppRequest;
import com.seedinc.orbit.miniapp.MiniAppDtos.MiniAppView;
import com.seedinc.orbit.security.CurrentUser;

import jakarta.validation.Valid;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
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

/**
 * The mini app catalogue (/mini-apps, /mini-app/:id). Administrators see every mini app; developers only their
 * company's, and new mini apps go to the developer's company.
 */
@RestController
@RequestMapping("/mini-apps")
@Transactional
public class MiniAppController {

  private static final SecureRandom RANDOM = new SecureRandom();

  private final MiniAppRepository apps;
  private final VersionRepository versions;
  private final CompanyRepository companies;

  public MiniAppController(MiniAppRepository apps, VersionRepository versions, CompanyRepository companies) {
    this.apps = apps;
    this.versions = versions;
    this.companies = companies;
  }

  @GetMapping
  @Transactional(readOnly = true)
  public PageResponse<MiniAppView> list(@RequestParam(required = false) String keyword,
                                        @RequestParam(required = false) Long company,
                                        @RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "20") int size) {
    Long scope = CurrentUser.get().scopeCompanyId();
    var spec = Specs.<MiniApp>keyword(keyword, "name", "description")
        .and(Specs.refEquals("company", scope != null ? scope : company));
    return PageResponse.of(apps.findAll(spec, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by("name"))),
        this::view);
  }

  @GetMapping("/{id}")
  @Transactional(readOnly = true)
  public MiniAppView get(@PathVariable long id) {
    return view(findAllowed(id));
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public MiniAppView create(@Valid @RequestBody MiniAppRequest r) {
    MiniApp app = new MiniApp();
    app.setApiKey(newApiKey());
    apply(r, app);
    return view(apps.save(app));
  }

  @PutMapping("/{id}")
  public MiniAppView update(@PathVariable long id, @Valid @RequestBody MiniAppRequest r) {
    MiniApp app = findAllowed(id);
    apply(r, app);
    return view(app);
  }

  /** Issues a new SDK API key; the old one stops working immediately. */
  @PostMapping("/{id}/api-key")
  public MiniAppView rotateApiKey(@PathVariable long id) {
    MiniApp app = findAllowed(id);
    app.setApiKey(newApiKey());
    return view(app);
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable long id) {
    apps.delete(findAllowed(id));
  }

  private void apply(MiniAppRequest r, MiniApp app) {
    CurrentUser me = CurrentUser.get();
    app.setName(r.name().trim());
    app.setDescription(r.description());
    app.setLogo(r.logo());
    app.setContactNumber(r.contactNumber());
    app.setRepositoryUrl(r.repositoryUrl());
    app.setBranch(r.branch());
    app.setInstallCommand(r.installCommand());
    app.setBuildCommand(r.buildCommand());
    app.setOutputDir(r.outputDir());
    if (r.clearAccessToken()) {
      app.setAccessToken(null);
    } else if (r.accessToken() != null && !r.accessToken().isBlank()) {
      app.setAccessToken(r.accessToken().trim());
    }
    // Developers always work in their own company; administrators choose.
    Long companyId = me.isAdmin() ? r.companyId() : me.companyId();
    if (!me.isAdmin() && companyId == null) {
      throw ApiException.forbidden("Your account is not linked to a company yet. Create your company on the dashboard, or ask its administrator to add you.");
    }
    app.setCompany(companyId == null ? null : companies.findById(companyId).orElseThrow(() -> ApiException.notFound("Company")));
  }

  MiniApp findAllowed(long id) {
    MiniApp app = apps.findById(id).orElseThrow(() -> ApiException.notFound("Mini app"));
    CurrentUser.get().requireCompany(app.getCompanyId());
    return app;
  }

  private MiniAppView view(MiniApp app) {
    int latest = versions.maxVersionNumber(app.getId());
    return MiniAppView.of(app, latest == 0 ? null : latest);
  }

  private static String newApiKey() {
    byte[] bytes = new byte[24];
    RANDOM.nextBytes(bytes);
    return "mk_" + HexFormat.of().formatHex(bytes);
  }
}
