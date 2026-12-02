package com.seedinc.orbit.messaging;

import java.util.Optional;

import com.seedinc.orbit.common.CrudRepository;

public interface TemplateRepository extends CrudRepository<Template> {

  Optional<Template> findByName(String name);
}
