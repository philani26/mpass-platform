package com.seedinc.orbit.analytics;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.seedinc.orbit.common.ApiException;
import com.seedinc.orbit.common.PageResponse;
import com.seedinc.orbit.common.Specs;
import com.seedinc.orbit.miniapp.ApiKeys;
import com.seedinc.orbit.miniapp.MiniApp;
import com.seedinc.orbit.miniapp.MiniAppRepository;
import com.seedinc.orbit.security.CurrentUser;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Custom analytics events (/events on the live site: event explorer, funnel and retention cards). Mini apps post
 * events with their API key; the console reads them per mini app.
 */
@RestController
@RequestMapping("/events")
@Transactional
public class EventController {

  public record EventIn(@NotBlank(message = "Event name is required") @Size(max = 120) String name,
                        @NotBlank(message = "installId is required") @Size(max = 120) String installId,
                        @Size(max = 120) String sessionId,
                        @Size(max = 120) String screen,
                        JsonNode properties,
                        LocalDateTime occurredAt) {
  }

  public record EventBatch(@NotEmpty(message = "Send at least one event") @Size(max = 500) List<@Valid EventIn> events) {
  }

  public record EventView(long id, String name, String installId, String sessionId, String screen, String properties,
                          LocalDateTime occurredAt) {

    static EventView of(Event e) {
      return new EventView(e.getId(), e.getName(), e.getInstallId(), e.getSessionId(), e.getScreen(), e.getProperties(), e.getOccurredAt());
    }
  }

  private final EventRepository events;
  private final MiniAppRepository apps;
  private final ApiKeys apiKeys;
  private final AnalyticsService analytics;
  private final ObjectMapper json;

  public EventController(EventRepository events, MiniAppRepository apps, ApiKeys apiKeys, AnalyticsService analytics, ObjectMapper json) {
    this.events = events;
    this.apps = apps;
    this.apiKeys = apiKeys;
    this.analytics = analytics;
    this.json = json;
  }

  /** SDK: record one or more events for the mini app identified by X-Api-Key. */
  @PostMapping
  @ResponseStatus(HttpStatus.ACCEPTED)
  public Map<String, Integer> ingest(@RequestHeader(value = ApiKeys.HEADER, required = false) String apiKey,
                                     @Valid @RequestBody EventBatch batch) {
    MiniApp app = apiKeys.require(apiKey);
    LocalDateTime now = LocalDateTime.now();
    List<Event> rows = batch.events().stream().map(e -> new Event(app, e.name().trim(), e.installId().trim(), e.sessionId(), e.screen(),
        toJson(e.properties()), e.occurredAt() == null || e.occurredAt().isAfter(now) ? now : e.occurredAt())).toList();
    events.saveAll(rows);
    return Map.of("accepted", rows.size());
  }

  /** Event explorer: newest first, filtered by name and/or install. */
  @GetMapping
  @Transactional(readOnly = true)
  public PageResponse<EventView> explore(@RequestParam long miniAppId,
                                         @RequestParam(required = false) String name,
                                         @RequestParam(required = false) String installId,
                                         @RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "25") int perPage) {
    allowedApp(miniAppId);
    var spec = Specs.<Event>refEquals("miniApp", miniAppId)
        .and(Specs.equalsIfPresent("name", name))
        .and(Specs.equalsIfPresent("installId", installId));
    return PageResponse.of(events.findAll(spec, PageRequest.of(Math.max(page, 0), Math.min(Math.max(perPage, 1), 200),
        Sort.by(Sort.Direction.DESC, "occurredAt"))), EventView::of);
  }

  /** Distinct event names and screens of a mini app (for the explorer, funnel and retention pickers). */
  @GetMapping("/names")
  @Transactional(readOnly = true)
  public Map<String, List<String>> names(@RequestParam long miniAppId) {
    allowedApp(miniAppId);
    return Map.of("names", events.names(miniAppId), "screens", events.screens(miniAppId));
  }

  /** Funnel card: comma-separated steps in order; {@code withinSession} requires one session. */
  @GetMapping("/funnel")
  @Transactional(readOnly = true)
  public List<AnalyticsService.FunnelStep> funnel(@RequestParam long miniAppId,
                                                  @RequestParam String steps,
                                                  @RequestParam(defaultValue = "false") boolean withinSession,
                                                  @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                                  @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
    allowedApp(miniAppId);
    List<String> names = Arrays.stream(steps.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    if (names.size() < 2) {
      throw ApiException.badRequest("Choose at least two steps.");
    }
    LocalDate end = to == null ? LocalDate.now() : to;
    LocalDate start = from == null ? end.minusDays(30) : from;
    return analytics.funnel(events.findInPeriod(miniAppId, start.atStartOfDay(), end.plusDays(1).atStartOfDay(), null), names, withinSession);
  }

  /** Retention card: weekly cohorts over the last {@code weeks} weeks, optionally counting only one screen. */
  @GetMapping("/retention")
  @Transactional(readOnly = true)
  public List<AnalyticsService.Cohort> retention(@RequestParam long miniAppId,
                                                 @RequestParam(required = false) String screen,
                                                 @RequestParam(defaultValue = "8") int weeks) {
    allowedApp(miniAppId);
    int span = Math.min(Math.max(weeks, 1), 26);
    LocalDate end = LocalDate.now().plusDays(1);
    return analytics.retention(events.findInPeriod(miniAppId, end.minusWeeks(span).atStartOfDay(), end.atStartOfDay(),
        screen == null || screen.isBlank() ? null : screen), span);
  }

  private void allowedApp(long miniAppId) {
    MiniApp app = apps.findById(miniAppId).orElseThrow(() -> ApiException.notFound("Mini app"));
    CurrentUser.get().requireCompany(app.getCompanyId());
  }

  private String toJson(JsonNode properties) {
    if (properties == null || properties.isNull()) {
      return null;
    }
    try {
      String text = json.writeValueAsString(properties);
      if (text.length() > 8000) {
        throw ApiException.badRequest("Event properties are too large (max 8000 characters of JSON).");
      }
      return text;
    } catch (JsonProcessingException e) {
      throw ApiException.badRequest("Event properties must be a JSON object.");
    }
  }
}
