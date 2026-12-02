package com.seedinc.orbit.messaging;

import com.seedinc.orbit.common.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * A notification template (the live site's template: name, required, type, subject, content). Content may use
 * {@code {{placeholders}}}. "Required" templates are used by the platform itself and cannot be deleted.
 */
@Entity
@Table(name = "templates")
public class Template extends BaseEntity {

  @NotBlank(message = "Name is required")
  @Size(max = 120)
  @Column(unique = true)
  private String name;

  @NotNull(message = "Type is required")
  @Enumerated(EnumType.STRING)
  private Channel type;

  @Size(max = 200)
  private String subject;

  @NotBlank(message = "Content is required")
  private String content;

  private boolean required;

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public Channel getType() {
    return type;
  }

  public void setType(Channel type) {
    this.type = type;
  }

  public String getSubject() {
    return subject;
  }

  public void setSubject(String subject) {
    this.subject = subject;
  }

  public String getContent() {
    return content;
  }

  public void setContent(String content) {
    this.content = content;
  }

  public boolean isRequired() {
    return required;
  }

  public void setRequired(boolean required) {
    this.required = required;
  }
}
