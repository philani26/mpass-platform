package com.seedinc.orbit.content;

import com.seedinc.orbit.common.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** A social media channel the platform posts to (/social-media-platforms). */
@Entity
@Table(name = "social_media_platforms")
public class SocialMediaPlatform extends BaseEntity {

  @NotBlank(message = "Name is required")
  @Size(max = 80)
  @Column(unique = true)
  private String name;

  @Size(max = 400)
  private String url;

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getUrl() {
    return url;
  }

  public void setUrl(String url) {
    this.url = url;
  }
}
