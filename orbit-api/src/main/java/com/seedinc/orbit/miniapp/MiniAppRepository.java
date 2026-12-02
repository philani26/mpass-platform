package com.seedinc.orbit.miniapp;

import java.util.Optional;

import com.seedinc.orbit.common.CrudRepository;

public interface MiniAppRepository extends CrudRepository<MiniApp> {

  Optional<MiniApp> findByApiKey(String apiKey);
}
