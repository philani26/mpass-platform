package com.seedinc.orbit.messaging;

import java.util.Map;

import org.springframework.stereotype.Service;

/** Renders a named template, falling back to built-in text when an administrator has not created it. */
@Service
public class TemplateRenderer {

  /** Built-in subject/body per platform template, used until a template with that name exists. */
  private static final Map<String, String[]> DEFAULTS = Map.of(
      "password-reset", new String[]{"Reset your Orbit password",
          "Hi {{firstName}},\n\nYour username is {{email}}. To set a new password, open:\n{{link}}\n\nThe link expires in {{minutes}} minutes. If you did not ask for this, ignore this e-mail."},
      "welcome", new String[]{"Welcome to Orbit", "Hi {{firstName}},\n\nYour Orbit account is ready. Sign in with {{email}}."},
      "version-published", new String[]{"{{miniApp}} {{version}} is available",
          "{{miniApp}} version {{version}} — {{title}}\n\n{{notes}}"});

  private final TemplateRepository templates;

  public TemplateRenderer(TemplateRepository templates) {
    this.templates = templates;
  }

  public Rendered render(String name, Map<String, ?> values) {
    String[] fallback = DEFAULTS.getOrDefault(name, new String[]{name, ""});
    return templates.findByName(name)
        .map(t -> new Rendered(fill(t.getSubject() == null ? fallback[0] : t.getSubject(), values), fill(t.getContent(), values)))
        .orElseGet(() -> new Rendered(fill(fallback[0], values), fill(fallback[1], values)));
  }

  public static String fill(String text, Map<String, ?> values) {
    String out = text == null ? "" : text;
    for (Map.Entry<String, ?> e : values.entrySet()) {
      out = out.replace("{{" + e.getKey() + "}}", String.valueOf(e.getValue() == null ? "" : e.getValue()));
    }
    return out;
  }

  public record Rendered(String subject, String body) {
  }
}
