package com.seedinc.orbit.security;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import com.seedinc.orbit.account.User;
import com.seedinc.orbit.config.OrbitProperties;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/** Issues the API token returned by login. */
@Service
public class TokenService {

  private final JwtEncoder encoder;
  private final OrbitProperties props;

  public TokenService(JwtEncoder encoder, OrbitProperties props) {
    this.encoder = encoder;
    this.props = props;
  }

  public String issue(User user) {
    Instant now = Instant.now();
    JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
        .issuer("orbit-api")
        .subject(String.valueOf(user.getId()))
        .issuedAt(now)
        .expiresAt(now.plus(props.jwtTtlMinutes(), ChronoUnit.MINUTES))
        .claim("email", user.getEmail())
        .claim("role", user.getRole().name());
    if (user.getCompany() != null) {
      claims.claim("companyId", user.getCompany().getId());
    }
    JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
    return encoder.encode(JwtEncoderParameters.from(header, claims.build())).getTokenValue();
  }

  public long ttlSeconds() {
    return props.jwtTtlMinutes() * 60;
  }
}
