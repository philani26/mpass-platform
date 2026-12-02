package com.seedinc.orbit.messaging;

import com.seedinc.orbit.common.ApiException;
import com.seedinc.orbit.common.CrudController;

import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Notification templates (administrators). */
@RestController
@RequestMapping("/templates")
@PreAuthorize("hasRole('ADMIN')")
public class TemplateController extends CrudController<Template> {

  public TemplateController(TemplateRepository repository) {
    super(repository, "Template", Sort.by("name"), "name", "subject");
  }

  @Override
  protected void apply(Template source, Template target) {
    target.setName(source.getName());
    target.setType(source.getType());
    target.setSubject(source.getSubject());
    target.setContent(source.getContent());
    target.setRequired(source.isRequired());
  }

  @Override
  protected void beforeDelete(Template template) {
    if (template.isRequired()) {
      throw ApiException.conflict("This template is required by the platform and cannot be deleted.");
    }
  }
}
