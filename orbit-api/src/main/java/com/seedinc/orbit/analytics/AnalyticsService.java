package com.seedinc.orbit.analytics;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

/** Funnel and retention calculations over a mini app's events. */
@Service
public class AnalyticsService {

  public record FunnelStep(String name, long installs, double conversion) {
  }

  /** Week 0 is the cohort's first week; {@code retained[n]} = share (0..1) of the cohort active in week n. */
  public record Cohort(LocalDate weekStart, long installs, List<Double> retained) {
  }

  /**
   * How many installs reached each step in order. A step only counts after the previous step happened; with
   * {@code withinSession} all steps must happen in the same session.
   */
  public List<FunnelStep> funnel(List<Event> events, List<String> steps, boolean withinSession) {
    Map<String, List<Event>> byJourney = events.stream()
        .collect(Collectors.groupingBy(e -> withinSession ? e.getInstallId() + "|" + e.getSessionId() : e.getInstallId(),
            LinkedHashMap::new, Collectors.toList()));
    long[] reached = new long[steps.size()];
    Map<Integer, Set<String>> installsPerStep = new HashMap<>();
    for (List<Event> journey : byJourney.values()) {
      int step = 0;
      for (Event e : journey) {
        if (step < steps.size() && e.getName().equals(steps.get(step))) {
          installsPerStep.computeIfAbsent(step, k -> new HashSet<>()).add(e.getInstallId());
          step++;
        }
      }
    }
    for (int i = 0; i < steps.size(); i++) {
      reached[i] = installsPerStep.getOrDefault(i, Set.of()).size();
    }
    List<FunnelStep> out = new ArrayList<>();
    for (int i = 0; i < steps.size(); i++) {
      double conversion = reached[0] == 0 ? 0 : (double) reached[i] / reached[0];
      out.add(new FunnelStep(steps.get(i), reached[i], Math.round(conversion * 1000) / 1000.0));
    }
    return out;
  }

  /** Weekly cohorts by each install's first event in the period, and the share active in each following week. */
  public List<Cohort> retention(List<Event> events, int weeks) {
    Map<String, LocalDate> firstWeek = new HashMap<>();
    Map<String, Set<LocalDate>> activeWeeks = new HashMap<>();
    for (Event e : events) {
      LocalDate week = e.getOccurredAt().toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
      firstWeek.merge(e.getInstallId(), week, (a, b) -> a.isBefore(b) ? a : b);
      activeWeeks.computeIfAbsent(e.getInstallId(), k -> new HashSet<>()).add(week);
    }
    Map<LocalDate, List<String>> cohorts = new TreeMap<>();
    firstWeek.forEach((install, week) -> cohorts.computeIfAbsent(week, k -> new ArrayList<>()).add(install));
    List<Cohort> out = new ArrayList<>();
    cohorts.forEach((week, installs) -> {
      List<Double> retained = new ArrayList<>();
      for (int n = 0; n < weeks; n++) {
        LocalDate target = week.plus(n, ChronoUnit.WEEKS);
        long active = installs.stream().filter(i -> activeWeeks.get(i).contains(target)).count();
        retained.add(Math.round((double) active / installs.size() * 1000) / 1000.0);
      }
      out.add(new Cohort(week, installs.size(), retained));
    });
    return out;
  }
}
