package com.seedinc.orbit.common;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.NoRepositoryBean;

/** A repository that also supports the keyword/filter specifications used by list screens. */
@NoRepositoryBean
public interface CrudRepository<E> extends JpaRepository<E, Long>, JpaSpecificationExecutor<E> {
}
