package com.seedinc.orbit.usage;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VersionUsageRepository extends JpaRepository<VersionUsage, Long> {

  /** Usage in [from, to), optionally for one company; with version and mini app loaded for the report. */
  @Query("""
      select u from VersionUsage u join fetch u.version v join fetch v.miniApp a
      where u.createdAt >= :from and u.createdAt < :to and (:companyId is null or a.company.id = :companyId)
        and (:miniAppId is null or a.id = :miniAppId)
      """)
  List<VersionUsage> findInPeriod(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to,
                                  @Param("companyId") Long companyId, @Param("miniAppId") Long miniAppId);

  long countByKind(VersionUsage.Kind kind);
}
