package com.seedinc.orbit.messaging;

import java.time.LocalDateTime;

import com.seedinc.orbit.common.BaseEntity;
import com.seedinc.orbit.company.Company;
import com.seedinc.orbit.miniapp.MiniApp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * A broadcast to users (/messages, /message/:id). The audience is a mini app's company, a company, or everyone;
 * it is drafted first and then sent on one channel.
 */
@Entity
@Table(name = "messages")
public class Message extends BaseEntity {

  public enum Status { DRAFT, SENT }

  @Column(nullable = false)
  private String title;

  @Column(nullable = false)
  private String content;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private Channel channel;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "company_id")
  private Company company;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "mini_app_id")
  private MiniApp miniApp;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private Status status = Status.DRAFT;

  @Column(nullable = false)
  private int recipients;

  @Column(name = "sent_at")
  private LocalDateTime sentAt;

  public String getTitle() {
    return title;
  }

  public void setTitle(String title) {
    this.title = title;
  }

  public String getContent() {
    return content;
  }

  public void setContent(String content) {
    this.content = content;
  }

  public Channel getChannel() {
    return channel;
  }

  public void setChannel(Channel channel) {
    this.channel = channel;
  }

  public Company getCompany() {
    return company;
  }

  public void setCompany(Company company) {
    this.company = company;
  }

  public MiniApp getMiniApp() {
    return miniApp;
  }

  public void setMiniApp(MiniApp miniApp) {
    this.miniApp = miniApp;
  }

  public Status getStatus() {
    return status;
  }

  public void setStatus(Status status) {
    this.status = status;
  }

  public int getRecipients() {
    return recipients;
  }

  public void setRecipients(int recipients) {
    this.recipients = recipients;
  }

  public LocalDateTime getSentAt() {
    return sentAt;
  }

  public void setSentAt(LocalDateTime sentAt) {
    this.sentAt = sentAt;
  }
}
