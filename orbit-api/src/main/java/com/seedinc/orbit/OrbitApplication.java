package com.seedinc.orbit;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/** Orbit platform API: accounts, companies, mini apps and their versions, messaging, analytics and site content. */
@SpringBootApplication
@ConfigurationPropertiesScan
public class OrbitApplication {

  public static void main(String[] args) {
    SpringApplication.run(OrbitApplication.class, args);
  }
}
