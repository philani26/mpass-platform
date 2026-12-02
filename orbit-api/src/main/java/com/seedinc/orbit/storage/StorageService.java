package com.seedinc.orbit.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import com.seedinc.orbit.common.ApiException;
import com.seedinc.orbit.config.OrbitProperties;

import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Stores uploads on the local disk under {@code orbit.storage-dir}: images (logos, profile pictures) in
 * {@code images/}, mini app packages in {@code packages/}. Stored names are random, so user file names never
 * become paths.
 */
@Service
public class StorageService {

  private static final Set<String> IMAGE_TYPES = Set.of("png", "jpg", "jpeg", "gif", "svg", "webp");
  private static final Set<String> PACKAGE_TYPES = Set.of("zip");

  private final Path root;

  public StorageService(OrbitProperties props) throws IOException {
    this.root = Path.of(props.storageDir()).toAbsolutePath().normalize();
    Files.createDirectories(root.resolve("images"));
    Files.createDirectories(root.resolve("packages"));
  }

  /** Saves an image and returns its stored name (served at /files/images/{name}). */
  public String saveImage(MultipartFile file) {
    return save(file, "images", IMAGE_TYPES, "Upload a PNG, JPG, GIF, SVG or WEBP image.");
  }

  /** Saves a mini app package (.zip) and returns its stored name. */
  public String savePackage(MultipartFile file) {
    return save(file, "packages", PACKAGE_TYPES, "Upload the mini app as a .zip package.");
  }

  public Resource load(String folder, String name) {
    Path path = root.resolve(folder).resolve(name).normalize();
    if (!path.startsWith(root.resolve(folder)) || !Files.isRegularFile(path)) {
      throw ApiException.notFound("File");
    }
    return new PathResource(path);
  }

  public void delete(String folder, String name) {
    if (name == null) {
      return;
    }
    try {
      Path path = root.resolve(folder).resolve(name).normalize();
      if (path.startsWith(root.resolve(folder))) {
        Files.deleteIfExists(path);
      }
    } catch (IOException e) {
      // A leftover file is harmless; the record no longer points at it.
    }
  }

  private String save(MultipartFile file, String folder, Set<String> allowed, String typeMessage) {
    if (file == null || file.isEmpty()) {
      throw ApiException.badRequest("Choose a file to upload.");
    }
    String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
    String ext = original.contains(".") ? original.substring(original.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT) : "";
    if (!allowed.contains(ext)) {
      throw new ApiException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, typeMessage);
    }
    String name = UUID.randomUUID() + "." + ext;
    try (InputStream in = file.getInputStream()) {
      Files.copy(in, root.resolve(folder).resolve(name), StandardCopyOption.REPLACE_EXISTING);
    } catch (IOException e) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "The file could not be saved.");
    }
    return name;
  }
}
