package com.seedinc.orbit.miniapp;

import com.seedinc.orbit.common.BaseEntity;
import com.seedinc.orbit.company.Company;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * A mini app in the catalogue (the live site's mini app: logo, name, description, contact number, company,
 * repository URL, branch, install / build commands, output dir, access token). The API key identifies the mini
 * app when its SDK reports analytics events and usage.
 */
@Entity
@Table(name = "mini_apps")
public class MiniApp extends BaseEntity {

  @Column(nullable = false)
  private String name;

  private String description;

  private String logo;

  @Column(name = "contact_number")
  private String contactNumber;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "company_id")
  private Company company;

  @Column(name = "repository_url")
  private String repositoryUrl;

  private String branch;

  @Column(name = "install_command")
  private String installCommand;

  @Column(name = "build_command")
  private String buildCommand;

  @Column(name = "output_dir")
  private String outputDir;

  /** Token for cloning a private repository; write-only through the API. */
  @Column(name = "access_token")
  private String accessToken;

  @Column(name = "api_key", nullable = false, unique = true)
  private String apiKey;

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  public String getLogo() {
    return logo;
  }

  public void setLogo(String logo) {
    this.logo = logo;
  }

  public String getContactNumber() {
    return contactNumber;
  }

  public void setContactNumber(String contactNumber) {
    this.contactNumber = contactNumber;
  }

  public Company getCompany() {
    return company;
  }

  public void setCompany(Company company) {
    this.company = company;
  }

  public String getRepositoryUrl() {
    return repositoryUrl;
  }

  public void setRepositoryUrl(String repositoryUrl) {
    this.repositoryUrl = repositoryUrl;
  }

  public String getBranch() {
    return branch;
  }

  public void setBranch(String branch) {
    this.branch = branch;
  }

  public String getInstallCommand() {
    return installCommand;
  }

  public void setInstallCommand(String installCommand) {
    this.installCommand = installCommand;
  }

  public String getBuildCommand() {
    return buildCommand;
  }

  public void setBuildCommand(String buildCommand) {
    this.buildCommand = buildCommand;
  }

  public String getOutputDir() {
    return outputDir;
  }

  public void setOutputDir(String outputDir) {
    this.outputDir = outputDir;
  }

  public String getAccessToken() {
    return accessToken;
  }

  public void setAccessToken(String accessToken) {
    this.accessToken = accessToken;
  }

  public String getApiKey() {
    return apiKey;
  }

  public void setApiKey(String apiKey) {
    this.apiKey = apiKey;
  }

  public Long getCompanyId() {
    return company == null ? null : company.getId();
  }
}
