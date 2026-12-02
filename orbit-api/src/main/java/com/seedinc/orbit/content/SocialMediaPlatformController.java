package com.seedinc.orbit.content;

import com.seedinc.orbit.common.CrudController;

import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Social media platforms (administrators). */
@RestController
@RequestMapping("/social-medias")
@PreAuthorize("hasRole('ADMIN')")
public class SocialMediaPlatformController extends CrudController<SocialMediaPlatform> {

  public SocialMediaPlatformController(SocialMediaPlatformRepository repository) {
    super(repository, "Social media platform", Sort.by("name"), "name");
  }

  @Override
  protected void apply(SocialMediaPlatform source, SocialMediaPlatform target) {
    target.setName(source.getName());
    target.setUrl(source.getUrl());
  }
}
