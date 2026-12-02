package com.seedinc.orbit.security;

import com.seedinc.orbit.account.Role;
import com.seedinc.orbit.common.ApiException;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/** The signed-in caller as read from the API token. */
public record CurrentUser(long id, Role role, Long companyId) {

  public static CurrentUser get() {
    if (!(SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken token)) {
      throw ApiException.forbidden("You are not signed in.");
    }
    Jwt jwt = token.getToken();
    Object company = jwt.getClaims().get("companyId");
    return new CurrentUser(Long.parseLong(jwt.getSubject()), Role.valueOf(jwt.getClaimAsString("role")),
        company == null ? null : ((Number) company).longValue());
  }

  public boolean isAdmin() {
    return role == Role.ADMIN;
  }

  /**
   * The company a developer's queries are limited to; null for administrators (all companies).
   * A developer without a company sees nothing company-owned.
   */
  public Long scopeCompanyId() {
    return isAdmin() ? null : (companyId == null ? -1L : companyId);
  }

  /** Throws unless the caller may work with records of this company. */
  public void requireCompany(Long recordCompanyId) {
    if (!isAdmin() && (recordCompanyId == null || !recordCompanyId.equals(companyId))) {
      throw ApiException.forbidden("This record belongs to another company.");
    }
  }
}
