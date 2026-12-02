package com.seedinc.orbit.miniapp;

import com.seedinc.orbit.common.ApiException;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Resolves the mini app calling an SDK endpoint from its {@code X-Api-Key} header. */
@Component
public class ApiKeys {

  public static final String HEADER = "X-Api-Key";

  private final MiniAppRepository apps;

  public ApiKeys(MiniAppRepository apps) {
    this.apps = apps;
  }

  public MiniApp require(String apiKey) {
    if (apiKey == null || apiKey.isBlank()) {
      throw new ApiException(HttpStatus.UNAUTHORIZED, "Send the mini app's API key in the X-Api-Key header.");
    }
    return apps.findByApiKey(apiKey.trim()).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Unknown API key."));
  }
}
