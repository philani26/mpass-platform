package com.seedinc.orbit.content;

import java.time.LocalDateTime;

import com.seedinc.orbit.common.ApiException;
import com.seedinc.orbit.common.PageResponse;
import com.seedinc.orbit.common.Specs;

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

/** Social media posts per platform (administrators). */
@RestController
@RequestMapping("/social-media-posts")
@PreAuthorize("hasRole('ADMIN')")
@Transactional
public class SocialMediaPostController {

  public record PostRequest(@NotNull(message = "Platform is required") Long platformId,
                            @NotBlank(message = "Title is required") @Size(max = 160) String title,
                            @NotBlank(message = "Content is required") @Size(max = 4000) String content,
                            @Size(max = 400) String imageUrl,
                            @Size(max = 400) String linkUrl,
                            LocalDateTime scheduledAt) {
  }

  public record PostView(long id, long platformId, String platformName, String title, String content, String imageUrl, String linkUrl,
                         SocialMediaPost.Status status, LocalDateTime scheduledAt, LocalDateTime publishedAt, LocalDateTime createdAt) {

    static PostView of(SocialMediaPost p) {
      return new PostView(p.getId(), p.getPlatform().getId(), p.getPlatform().getName(), p.getTitle(), p.getContent(), p.getImageUrl(),
          p.getLinkUrl(), p.getStatus(), p.getScheduledAt(), p.getPublishedAt(), p.getCreatedAt());
    }
  }

  private final SocialMediaPostRepository posts;
  private final SocialMediaPlatformRepository platforms;

  public SocialMediaPostController(SocialMediaPostRepository posts, SocialMediaPlatformRepository platforms) {
    this.posts = posts;
    this.platforms = platforms;
  }

  @GetMapping
  @Transactional(readOnly = true)
  public PageResponse<PostView> list(@RequestParam(required = false) Long platformId,
                                     @RequestParam(required = false) String keyword,
                                     @RequestParam(defaultValue = "0") int page,
                                     @RequestParam(defaultValue = "20") int size) {
    var spec = Specs.<SocialMediaPost>refEquals("platform", platformId).and(Specs.keyword(keyword, "title", "content"));
    return PageResponse.of(posts.findAll(spec, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
        Sort.by(Sort.Direction.DESC, "createdAt"))), PostView::of);
  }

  @GetMapping("/{id}")
  @Transactional(readOnly = true)
  public PostView get(@PathVariable long id) {
    return PostView.of(find(id));
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public PostView create(@Valid @RequestBody PostRequest r) {
    SocialMediaPost p = new SocialMediaPost();
    apply(r, p);
    return PostView.of(posts.save(p));
  }

  @PutMapping("/{id}")
  public PostView update(@PathVariable long id, @Valid @RequestBody PostRequest r) {
    SocialMediaPost p = find(id);
    if (p.getStatus() == SocialMediaPost.Status.PUBLISHED) {
      throw ApiException.conflict("Published posts cannot be edited.");
    }
    apply(r, p);
    return PostView.of(p);
  }

  /** Records that the post went out on its platform. */
  @PostMapping("/{id}/publish")
  public PostView publish(@PathVariable long id) {
    SocialMediaPost p = find(id);
    p.setStatus(SocialMediaPost.Status.PUBLISHED);
    p.setPublishedAt(LocalDateTime.now());
    return PostView.of(p);
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable long id) {
    posts.delete(find(id));
  }

  private void apply(PostRequest r, SocialMediaPost p) {
    p.setPlatform(platforms.findById(r.platformId()).orElseThrow(() -> ApiException.notFound("Social media platform")));
    p.setTitle(r.title().trim());
    p.setContent(r.content());
    p.setImageUrl(r.imageUrl());
    p.setLinkUrl(r.linkUrl());
    p.setScheduledAt(r.scheduledAt());
    p.setStatus(r.scheduledAt() != null ? SocialMediaPost.Status.SCHEDULED : SocialMediaPost.Status.DRAFT);
  }

  private SocialMediaPost find(long id) {
    return posts.findById(id).orElseThrow(() -> ApiException.notFound("Post"));
  }
}
