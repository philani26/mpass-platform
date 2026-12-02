package com.seedinc.orbit.account;

import java.util.List;
import java.util.Optional;

import com.seedinc.orbit.common.CrudRepository;

public interface UserRepository extends CrudRepository<User> {

  Optional<User> findByEmailIgnoreCase(String email);

  boolean existsByEmailIgnoreCase(String email);

  boolean existsByRole(Role role);

  List<User> findByActiveTrue();

  List<User> findByActiveTrueAndCompanyId(Long companyId);
}
