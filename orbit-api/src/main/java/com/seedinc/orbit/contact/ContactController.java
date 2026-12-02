package com.seedinc.orbit.contact;

import com.seedinc.orbit.common.ApiException;
import com.seedinc.orbit.common.PageResponse;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The public Contact form; administrators read the enquiries and mark them handled. */
@RestController
@RequestMapping("/contact")
@Transactional
public class ContactController {

  public record ContactRequest(@NotBlank(message = "Name is required") @Size(max = 120) String name,
                               @NotBlank(message = "Email is required") @Email(message = "Enter a valid e-mail address") @Size(max = 160) String email,
                               @Size(max = 160) String organisation,
                               @NotBlank(message = "Message is required") @Size(max = 4000) String message) {
  }

  private final ContactMessageRepository messages;

  public ContactController(ContactMessageRepository messages) {
    this.messages = messages;
  }

  @PostMapping
  @ResponseStatus(HttpStatus.ACCEPTED)
  public void submit(@Valid @RequestBody ContactRequest r) {
    messages.save(new ContactMessage(r.name().trim(), r.email().trim(), r.organisation(), r.message()));
  }

  @GetMapping
  @PreAuthorize("hasRole('ADMIN')")
  @Transactional(readOnly = true)
  public PageResponse<ContactMessage> list(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
    return PageResponse.of(messages.findAll(PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
        Sort.by(Sort.Order.asc("handled"), Sort.Order.desc("createdAt")))));
  }

  @PostMapping("/{id}/handled")
  @PreAuthorize("hasRole('ADMIN')")
  public ContactMessage markHandled(@PathVariable long id) {
    ContactMessage m = messages.findById(id).orElseThrow(() -> ApiException.notFound("Enquiry"));
    m.setHandled(true);
    return m;
  }
}
