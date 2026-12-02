package com.seedinc.orbit.account;

import com.seedinc.orbit.config.OrbitProperties;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Creates the first administrator (ADMIN_EMAIL / ADMIN_PASSWORD) when the platform has none. */
@Component
public class AdminBootstrap implements ApplicationRunner {

  private static final Logger LOG = LoggerFactory.getLogger(AdminBootstrap.class);

  private final UserRepository users;
  private final PasswordEncoder encoder;
  private final OrbitProperties props;

  public AdminBootstrap(UserRepository users, PasswordEncoder encoder, OrbitProperties props) {
    this.users = users;
    this.encoder = encoder;
    this.props = props;
  }

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    if (users.existsByRole(Role.ADMIN)) {
      return;
    }
    User admin = new User();
    admin.setFirstName("Platform");
    admin.setLastName("Administrator");
    admin.setEmail(props.adminEmail().toLowerCase());
    admin.setContactNumber("0000000000");
    admin.setPasswordHash(encoder.encode(props.adminPassword()));
    admin.setRole(Role.ADMIN);
    admin.setActive(true);
    users.save(admin);
    LOG.warn("Created the first administrator {}. Sign in and change its password (or set ADMIN_EMAIL / ADMIN_PASSWORD).",
        props.adminEmail());
  }
}
