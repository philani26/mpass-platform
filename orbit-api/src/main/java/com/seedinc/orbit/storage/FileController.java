package com.seedinc.orbit.storage;

import java.util.Map;

import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Image uploads (logos, profile pictures) for signed-in users, served publicly by their random name. */
@RestController
@RequestMapping("/files")
public class FileController {

  private final StorageService storage;

  public FileController(StorageService storage) {
    this.storage = storage;
  }

  /** Returns {@code {name, url}}; store {@code url} in the logo / profilePicture field. */
  @PostMapping(value = "/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public Map<String, String> uploadImage(@RequestParam("file") MultipartFile file) {
    String name = storage.saveImage(file);
    return Map.of("name", name, "url", "files/images/" + name);
  }

  @GetMapping("/images/{name}")
  public ResponseEntity<Resource> image(@PathVariable String name) {
    Resource image = storage.load("images", name);
    return ResponseEntity.ok()
        .contentType(MediaTypeFactory.getMediaType(name).orElse(MediaType.APPLICATION_OCTET_STREAM))
        .cacheControl(CacheControl.maxAge(java.time.Duration.ofDays(30)).cachePublic())
        .body(image);
  }
}
