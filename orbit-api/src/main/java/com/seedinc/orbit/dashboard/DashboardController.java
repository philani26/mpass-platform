package com.seedinc.orbit.dashboard;

import java.util.List;

import com.seedinc.orbit.account.UserRepository;
import com.seedinc.orbit.common.Specs;
import com.seedinc.orbit.company.CompanyRepository;
import com.seedinc.orbit.contact.ContactMessageRepository;
import com.seedinc.orbit.miniapp.MiniApp;
import com.seedinc.orbit.miniapp.MiniAppRepository;
import com.seedinc.orbit.miniapp.Version;
import com.seedinc.orbit.miniapp.VersionDtos.VersionView;
import com.seedinc.orbit.miniapp.VersionRepository;
import com.seedinc.orbit.security.CurrentUser;
import com.seedinc.orbit.usage.VersionUsage;
import com.seedinc.orbit.usage.VersionUsageRepository;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Console home (/dashboard): headline numbers and the latest versions, scoped to the caller's company. */
@RestController
@RequestMapping("/dashboard")
@Transactional(readOnly = true)
public class DashboardController {

  public record Dashboard(long miniApps, long publishedVersions, long companies, long users, long downloads, long opens,
                          long openEnquiries, List<VersionView> latestVersions) {
  }

  private final MiniAppRepository apps;
  private final VersionRepository versions;
  private final CompanyRepository companies;
  private final UserRepository users;
  private final VersionUsageRepository usage;
  private final ContactMessageRepository enquiries;

  public DashboardController(MiniAppRepository apps, VersionRepository versions, CompanyRepository companies, UserRepository users,
                             VersionUsageRepository usage, ContactMessageRepository enquiries) {
    this.apps = apps;
    this.versions = versions;
    this.companies = companies;
    this.users = users;
    this.usage = usage;
    this.enquiries = enquiries;
  }

  @GetMapping
  public Dashboard get() {
    CurrentUser me = CurrentUser.get();
    Long scope = me.scopeCompanyId();
    Specification<Version> inScope = scope == null ? null : (root, q, cb) -> cb.equal(root.get("miniApp").get("company").get("id"), scope);
    var latest = versions.findAll(inScope, PageRequest.of(0, 5, Sort.by(Sort.Direction.DESC, "createdAt")))
        .map(VersionView::of).getContent();
    if (scope == null) {
      return new Dashboard(apps.count(), versions.countByStatus(Version.Status.PUBLISHED), companies.count(), users.count(),
          usage.countByKind(VersionUsage.Kind.DOWNLOAD), usage.countByKind(VersionUsage.Kind.OPEN), enquiries.countByHandledFalse(), latest);
    }
    long published = versions.count((root, q, cb) -> cb.and(cb.equal(root.get("status"), Version.Status.PUBLISHED),
        cb.equal(root.get("miniApp").get("company").get("id"), scope)));
    return new Dashboard(apps.count(Specs.<MiniApp>refEquals("company", scope)), published, 1, 0, 0, 0, 0, latest);
  }
}
