package com.seedinc.orbit.miniapp;

import com.seedinc.orbit.common.CrudRepository;

public interface BuildRepository extends CrudRepository<Build> {

  boolean existsByVersionIdAndStatusIn(long versionId, java.util.Collection<Build.Status> statuses);
}
