package com.seedinc.orbit.company;

import com.seedinc.orbit.common.BaseEntity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** An organisation that owns mini apps (the live site's "company": logo, name, registration). */
@Entity
@Table(name = "companies")
public class Company extends BaseEntity {

  @NotBlank(message = "Name is required")
  @Size(max = 160)
  private String name;

  @Size(max = 60)
  private String registration;

  @Size(max = 400)
  private String logo;

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getRegistration() {
    return registration;
  }

  public void setRegistration(String registration) {
    this.registration = registration;
  }

  public String getLogo() {
    return logo;
  }

  public void setLogo(String logo) {
    this.logo = logo;
  }
}
