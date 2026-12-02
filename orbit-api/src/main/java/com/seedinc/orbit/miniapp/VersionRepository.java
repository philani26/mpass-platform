package com.seedinc.orbit.miniapp;

import java.util.Optional;

import com.seedinc.orbit.common.CrudRepository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VersionRepository extends CrudRepository<Version> {

  @Query("select coalesce(max(v.versionNumber), 0) from Version v where v.miniApp.id = :miniAppId")
  int maxVersionNumber(@Param("miniAppId") long miniAppId);

  Optional<Version> findByMiniAppIdAndVersionNumber(long miniAppId, int versionNumber);

  long countByStatus(Version.Status status);
}
