package com.seedinc.orbit.usage;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;

import com.seedinc.orbit.common.ApiException;
import com.seedinc.orbit.miniapp.ApiKeys;
import com.seedinc.orbit.miniapp.MiniApp;
import com.seedinc.orbit.miniapp.Version;
import com.seedinc.orbit.miniapp.VersionRepository;
import com.seedinc.orbit.security.CurrentUser;
import com.seedinc.orbit.storage.StorageService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Package downloads (/downloads/:id) and version usage (/usage-report): the super app downloads a published
 * package and reports opens; the report summarises both per mini app and per day for a month.
 */
@RestController
@Transactional
public class UsageController {

  public record OpenReport(@NotNull(message = "Version number is required") @Min(1) Integer versionNumber,
                           @Size(max = 120) String installId) {
  }

  public record DayRow(LocalDate date, long downloads, long opens) {
  }

  public record AppRow(long miniAppId, String miniApp, long downloads, long opens, long uniqueInstalls) {
  }

  public record UsageReport(int year, int month, long downloads, long opens, long uniqueInstalls, List<DayRow> days, List<AppRow> apps) {
  }

  private final VersionRepository versions;
  private final VersionUsageRepository usage;
  private final StorageService storage;
  private final ApiKeys apiKeys;

  public UsageController(VersionRepository versions, VersionUsageRepository usage, StorageService storage, ApiKeys apiKeys) {
    this.versions = versions;
    this.usage = usage;
    this.storage = storage;
    this.apiKeys = apiKeys;
  }

  /** Downloads a published version's package (the super app installs it); counted as a DOWNLOAD. */
  @GetMapping("/downloads/{versionId}")
  public ResponseEntity<Resource> download(@PathVariable long versionId, @RequestParam(required = false) String installId) {
    Version v = versions.findById(versionId).orElseThrow(() -> ApiException.notFound("Version"));
    if (v.getStatus() != Version.Status.PUBLISHED || v.getPackagePath() == null) {
      throw ApiException.notFound("Published package");
    }
    Resource file = storage.load("packages", v.getPackagePath());
    usage.save(new VersionUsage(v, VersionUsage.Kind.DOWNLOAD, installId));
    String name = v.getMiniApp().getName().replaceAll("[^A-Za-z0-9._-]+", "-") + "-v" + v.getVersionNumber() + ".zip";
    return ResponseEntity.ok()
        .contentType(MediaType.parseMediaType("application/zip"))
        .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(name).build().toString())
        .body(file);
  }

  /** SDK: the super app opened version N of the mini app identified by X-Api-Key. */
  @PostMapping("/version-usage")
  @ResponseStatus(HttpStatus.ACCEPTED)
  public void reportOpen(@RequestHeader(value = ApiKeys.HEADER, required = false) String apiKey, @Valid @RequestBody OpenReport r) {
    MiniApp app = apiKeys.require(apiKey);
    Version v = versions.findByMiniAppIdAndVersionNumber(app.getId(), r.versionNumber())
        .orElseThrow(() -> ApiException.notFound("Version " + r.versionNumber()));
    usage.save(new VersionUsage(v, VersionUsage.Kind.OPEN, r.installId()));
  }

  /** Monthly usage report (/usage-report), limited to the caller's company for developers. */
  @GetMapping("/version-usage/report")
  @Transactional(readOnly = true)
  public UsageReport report(@RequestParam int year, @RequestParam int month, @RequestParam(required = false) Long miniAppId) {
    if (month < 1 || month > 12) {
      throw ApiException.badRequest("Month must be 1 to 12.");
    }
    YearMonth ym = YearMonth.of(year, month);
    List<VersionUsage> rows = usage.findInPeriod(ym.atDay(1).atStartOfDay(), ym.plusMonths(1).atDay(1).atStartOfDay(),
        CurrentUser.get().scopeCompanyId(), miniAppId);

    Map<LocalDate, long[]> perDay = new TreeMap<>();
    for (int d = 1; d <= ym.lengthOfMonth(); d++) {
      perDay.put(ym.atDay(d), new long[2]);
    }
    rows.forEach(u -> perDay.get(u.getCreatedAt().toLocalDate())[u.getKind() == VersionUsage.Kind.DOWNLOAD ? 0 : 1]++);

    Map<MiniApp, List<VersionUsage>> perApp = rows.stream()
        .collect(Collectors.groupingBy(u -> u.getVersion().getMiniApp(), LinkedHashMap::new, Collectors.toList()));
    List<AppRow> apps = perApp.entrySet().stream()
        .map(e -> new AppRow(e.getKey().getId(), e.getKey().getName(), count(e.getValue(), VersionUsage.Kind.DOWNLOAD),
            count(e.getValue(), VersionUsage.Kind.OPEN), uniqueInstalls(e.getValue())))
        .sorted(Comparator.comparingLong(AppRow::opens).thenComparingLong(AppRow::downloads).reversed())
        .toList();

    return new UsageReport(year, month, count(rows, VersionUsage.Kind.DOWNLOAD), count(rows, VersionUsage.Kind.OPEN), uniqueInstalls(rows),
        perDay.entrySet().stream().map(e -> new DayRow(e.getKey(), e.getValue()[0], e.getValue()[1])).toList(), apps);
  }

  private static long count(List<VersionUsage> rows, VersionUsage.Kind kind) {
    return rows.stream().filter(u -> u.getKind() == kind).count();
  }

  private static long uniqueInstalls(List<VersionUsage> rows) {
    return rows.stream().map(VersionUsage::getInstallId).filter(Objects::nonNull).distinct().count();
  }
}
