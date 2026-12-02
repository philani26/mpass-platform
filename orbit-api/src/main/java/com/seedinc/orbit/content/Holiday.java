package com.seedinc.orbit.content;

import java.time.LocalDate;

import com.seedinc.orbit.common.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** A public holiday the super app shows (and mini apps can read); {@code recurring} repeats every year. */
@Entity
@Table(name = "holidays")
public class Holiday extends BaseEntity {

  @NotBlank(message = "Name is required")
  @Size(max = 120)
  private String name;

  @NotNull(message = "Date is required")
  @Column(name = "holiday_date")
  private LocalDate date;

  private boolean recurring;

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public LocalDate getDate() {
    return date;
  }

  public void setDate(LocalDate date) {
    this.date = date;
  }

  public boolean isRecurring() {
    return recurring;
  }

  public void setRecurring(boolean recurring) {
    this.recurring = recurring;
  }
}
