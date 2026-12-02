package com.seedinc.orbit.messaging;

import java.time.LocalDateTime;
import java.util.List;

import com.seedinc.orbit.account.User;
import com.seedinc.orbit.account.UserRepository;
import com.seedinc.orbit.common.ApiException;
import com.seedinc.orbit.common.PageResponse;
import com.seedinc.orbit.common.Specs;
import com.seedinc.orbit.company.CompanyRepository;
import com.seedinc.orbit.miniapp.MiniAppRepository;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Broadcast messages to users (administrators). */
@RestController
@RequestMapping("/messages")
@PreAuthorize("hasRole('ADMIN')")
@Transactional
public class MessageController {

  public record MessageRequest(@NotBlank(message = "Title is required") @Size(max = 160) String title,
                               @NotBlank(message = "Content is required") @Size(max = 4000) String content,
                               @NotNull(message = "Channel is required") Channel channel,
                               Long companyId,
                               Long miniAppId) {
  }

  public record MessageView(long id, String title, String content, Channel channel, Long companyId, String companyName,
                            Long miniAppId, String miniAppName, Message.Status status, int recipients, LocalDateTime sentAt,
                            LocalDateTime createdAt) {

    static MessageView of(Message m) {
      return new MessageView(m.getId(), m.getTitle(), m.getContent(), m.getChannel(),
          m.getCompany() == null ? null : m.getCompany().getId(), m.getCompany() == null ? null : m.getCompany().getName(),
          m.getMiniApp() == null ? null : m.getMiniApp().getId(), m.getMiniApp() == null ? null : m.getMiniApp().getName(),
          m.getStatus(), m.getRecipients(), m.getSentAt(), m.getCreatedAt());
    }
  }

  private final MessageRepository messages;
  private final CompanyRepository companies;
  private final MiniAppRepository apps;
  private final UserRepository users;
  private final Notifier notifier;

  public MessageController(MessageRepository messages, CompanyRepository companies, MiniAppRepository apps, UserRepository users,
                           Notifier notifier) {
    this.messages = messages;
    this.companies = companies;
    this.apps = apps;
    this.users = users;
    this.notifier = notifier;
  }

  @GetMapping
  @Transactional(readOnly = true)
  public PageResponse<MessageView> list(@RequestParam(required = false) String keyword,
                                        @RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "20") int size) {
    return PageResponse.of(messages.findAll(Specs.keyword(keyword, "title", "content"),
        PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by(Sort.Direction.DESC, "createdAt"))), MessageView::of);
  }

  @GetMapping("/{id}")
  @Transactional(readOnly = true)
  public MessageView get(@PathVariable long id) {
    return MessageView.of(find(id));
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public MessageView create(@Valid @RequestBody MessageRequest r) {
    Message m = new Message();
    apply(r, m);
    return MessageView.of(messages.save(m));
  }

  @PutMapping("/{id}")
  public MessageView update(@PathVariable long id, @Valid @RequestBody MessageRequest r) {
    Message m = find(id);
    requireDraft(m);
    apply(r, m);
    return MessageView.of(m);
  }

  /** Sends the draft to its audience on its channel. */
  @PostMapping("/{id}/send")
  public MessageView send(@PathVariable long id) {
    Message m = find(id);
    requireDraft(m);
    List<User> audience = audience(m);
    for (User u : audience) {
      String to = switch (m.getChannel()) {
        case EMAIL -> u.getEmail();
        case PUSH -> String.valueOf(u.getId());
        case SMS, WHATSAPP -> u.getContactNumber();
      };
      notifier.send(m.getChannel(), to, m.getTitle(), m.getContent());
    }
    m.setRecipients(audience.size());
    m.setStatus(Message.Status.SENT);
    m.setSentAt(LocalDateTime.now());
    return MessageView.of(m);
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable long id) {
    messages.delete(find(id));
  }

  private List<User> audience(Message m) {
    Long companyId = m.getMiniApp() != null ? m.getMiniApp().getCompanyId() : m.getCompany() != null ? m.getCompany().getId() : null;
    return companyId == null ? users.findByActiveTrue() : users.findByActiveTrueAndCompanyId(companyId);
  }

  private void apply(MessageRequest r, Message m) {
    m.setTitle(r.title().trim());
    m.setContent(r.content());
    m.setChannel(r.channel());
    m.setCompany(r.companyId() == null ? null : companies.findById(r.companyId()).orElseThrow(() -> ApiException.notFound("Company")));
    m.setMiniApp(r.miniAppId() == null ? null : apps.findById(r.miniAppId()).orElseThrow(() -> ApiException.notFound("Mini app")));
  }

  private Message find(long id) {
    return messages.findById(id).orElseThrow(() -> ApiException.notFound("Message"));
  }

  private static void requireDraft(Message m) {
    if (m.getStatus() != Message.Status.DRAFT) {
      throw ApiException.conflict("This message has already been sent.");
    }
  }
}
