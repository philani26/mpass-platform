package com.seedinc.orbit.analytics;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EventRepository extends JpaRepository<Event, Long>, JpaSpecificationExecutor<Event> {

  @Query("select distinct e.name from Event e where e.miniApp.id = :miniAppId order by e.name")
  List<String> names(@Param("miniAppId") long miniAppId);

  @Query("select distinct e.screen from Event e where e.miniApp.id = :miniAppId and e.screen is not null order by e.screen")
  List<String> screens(@Param("miniAppId") long miniAppId);

  /** Events of a mini app in [from, to), oldest first (input for funnels and retention). */
  @Query("""
      select e from Event e where e.miniApp.id = :miniAppId and e.occurredAt >= :from and e.occurredAt < :to
        and (:screen is null or e.screen = :screen)
      order by e.occurredAt
      """)
  List<Event> findInPeriod(@Param("miniAppId") long miniAppId, @Param("from") LocalDateTime from, @Param("to") LocalDateTime to,
                           @Param("screen") String screen);
}
