package com.seedinc.orbit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.seedinc.orbit.account.PasswordResetTokenRepository;
import com.seedinc.orbit.messaging.Channel;
import com.seedinc.orbit.messaging.Notifier;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** End-to-end API flows over HTTP (MockMvc) against the Flyway-migrated H2 database. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiFlowTest {

  /** Records notifications instead of logging them. */
  static final List<String[]> SENT = new ArrayList<>();

  @TestConfiguration
  static class CapturingNotifier {
    @Bean
    @Primary
    Notifier capturingNotifier() {
      return (Channel channel, String to, String subject, String body) -> SENT.add(new String[]{channel.name(), to, subject, body});
    }
  }

  @Autowired
  MockMvc mvc;
  @Autowired
  ObjectMapper json;
  @Autowired
  PasswordResetTokenRepository resetTokens;

  // ---------- helpers ----------

  private ResultActions call(MockHttpServletRequestBuilder req, String token, Object body) throws Exception {
    if (token != null) {
      req.header("Authorization", "Bearer " + token);
    }
    if (body != null) {
      req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
    }
    return mvc.perform(req);
  }

  private JsonNode body(ResultActions r) throws Exception {
    return json.readTree(r.andReturn().getResponse().getContentAsString());
  }

  private String login(String email, String password) throws Exception {
    return body(call(post("/users/login"), null, Map.of("username", email, "password", password)).andExpect(status().isOk()))
        .get("token").asText();
  }

  private String admin() throws Exception {
    return login("admin@test.local", "Admin!12345");
  }

  private Map<String, Object> registration(String email) {
    return Map.of("firstName", "Thandi", "lastName", "Mokoena", "email", email, "contactNumber", "082 555 0142",
        "password", "Secure!2026", "passwordCheck", "Secure!2026");
  }

  /** Registers a developer, links them to a new company (as admin) and returns {token, companyId}. */
  private String[] developerInNewCompany(String email, String company) throws Exception {
    String admin = admin();
    long companyId = body(call(post("/companies"), admin, Map.of("name", company, "registration", "2024/000001/07"))
        .andExpect(status().isCreated())).get("id").asLong();
    long userId = body(call(post("/users/register"), null, registration(email)).andExpect(status().isCreated())).get("id").asLong();
    call(put("/users/" + userId), admin, Map.of("firstName", "Thandi", "lastName", "Mokoena", "email", email, "contactNumber", "082 555 0142",
        "role", "DEVELOPER", "companyId", companyId, "active", true)).andExpect(status().isOk());
    return new String[]{login(email, "Secure!2026"), String.valueOf(companyId)};
  }

  private long createMiniApp(String token, String name) throws Exception {
    return body(call(post("/mini-apps"), token, Map.of("name", name, "description", "Pay your electricity", "repositoryUrl",
        "https://git.example/elec.git", "branch", "main", "installCommand", "npm ci", "buildCommand", "npm run build", "outputDir", "dist",
        "accessToken", "secret-token")).andExpect(status().isCreated())).get("id").asLong();
  }

  // ---------- account flow ----------

  @Test
  void registerLoginAndProfile() throws Exception {
    call(post("/users/register"), null, registration("dev1@example.com"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.role").value("DEVELOPER"))
        .andExpect(jsonPath("$.passwordHash").doesNotExist());
    assertThat(SENT).anyMatch(s -> s[1].equals("dev1@example.com") && s[2].contains("Welcome"));

    call(post("/users/register"), null, registration("DEV1@example.com")).andExpect(status().isConflict());

    String token = login("dev1@example.com", "Secure!2026");
    call(get("/users/profile"), token, null).andExpect(status().isOk()).andExpect(jsonPath("$.email").value("dev1@example.com"));
    call(put("/users/profile"), token, Map.of("firstName", "Thandiwe", "lastName", "Mokoena", "email", "dev1@example.com",
        "contactNumber", "0825550142", "password", "")).andExpect(status().isOk()).andExpect(jsonPath("$.firstName").value("Thandiwe"));

    call(post("/users/login"), null, Map.of("username", "dev1@example.com", "password", "wrong")).andExpect(status().isUnauthorized());
  }

  @Test
  void registrationValidation() throws Exception {
    var mismatch = new java.util.HashMap<>(registration("dev2@example.com"));
    mismatch.put("passwordCheck", "Different!2026");
    call(post("/users/register"), null, mismatch).andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("Please confirm the password"));

    var weak = new java.util.HashMap<>(registration("dev2@example.com"));
    weak.put("password", "short");
    weak.put("passwordCheck", "short");
    weak.put("email", "not-an-email");
    call(post("/users/register"), null, weak).andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fields.password").exists())
        .andExpect(jsonPath("$.fields.email").exists());
  }

  @Test
  void forgotUsernameThenUpdatePassword() throws Exception {
    call(post("/users/register"), null, registration("dev3@example.com")).andExpect(status().isCreated());
    call(post("/users/reset-login"), null, Map.of("username", "dev3@example.com")).andExpect(status().isAccepted());
    // Unknown usernames get the same answer (no account enumeration).
    call(post("/users/reset-login"), null, Map.of("username", "nobody@example.com")).andExpect(status().isAccepted());

    String[] mail = SENT.stream().filter(s -> s[1].equals("dev3@example.com") && s[2].contains("Reset")).reduce((a, b) -> b).orElseThrow();
    String otp = mail[3].replaceAll("(?s).*update-password/([0-9a-f]+).*", "$1");
    assertThat(resetTokens.findByOtp(otp)).isPresent();

    call(post("/users/update-password/" + otp), null, Map.of("password", "Brand!New2026", "passwordCheck", "Brand!New2026"))
        .andExpect(status().isNoContent());
    login("dev3@example.com", "Brand!New2026");
    // The link works once.
    call(post("/users/update-password/" + otp), null, Map.of("password", "Other!New2026", "passwordCheck", "Other!New2026"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void developerCreatesOwnCompany() throws Exception {
    call(post("/users/register"), null, registration("founder@example.com")).andExpect(status().isCreated());
    String token = login("founder@example.com", "Secure!2026");
    // Without a company a developer cannot create mini apps.
    call(post("/mini-apps"), token, Map.of("name", "Too early")).andExpect(status().isForbidden());

    JsonNode linked = body(call(post("/users/profile/company"), token, Map.of("name", "Founder Ltd", "registration", "2026/000001/07"))
        .andExpect(status().isCreated()));
    assertThat(linked.get("user").get("companyName").asText()).isEqualTo("Founder Ltd");
    String fresh = linked.get("token").asText();

    call(post("/mini-apps"), fresh, Map.of("name", "First app")).andExpect(status().isCreated())
        .andExpect(jsonPath("$.companyName").value("Founder Ltd"));
    call(post("/users/profile/company"), fresh, Map.of("name", "Second Ltd")).andExpect(status().isConflict());
    call(post("/users/profile/company"), fresh, Map.of("name", "")).andExpect(status().isBadRequest());
  }

  // ---------- security & scoping ----------

  @Test
  void permissionsAndCompanyScoping() throws Exception {
    call(get("/mini-apps"), null, null).andExpect(status().isUnauthorized());

    String[] a = developerInNewCompany("scope-a@example.com", "Company A");
    String[] b = developerInNewCompany("scope-b@example.com", "Company B");
    long appA = createMiniApp(a[0], "Electricity A");

    call(get("/users"), a[0], null).andExpect(status().isForbidden());
    call(post("/companies"), a[0], Map.of("name", "Sneaky")).andExpect(status().isForbidden());

    call(get("/mini-apps/" + appA), a[0], null).andExpect(status().isOk())
        .andExpect(jsonPath("$.companyId").value(Long.parseLong(a[1])))
        .andExpect(jsonPath("$.hasAccessToken").value(true))
        .andExpect(jsonPath("$.accessToken").doesNotExist());
    call(get("/mini-apps/" + appA), b[0], null).andExpect(status().isForbidden());
    assertThat(body(call(get("/mini-apps"), b[0], null)).get("content")).isEmpty();
    call(get("/mini-apps/" + appA), admin(), null).andExpect(status().isOk());
  }

  // ---------- mini app lifecycle ----------

  @Test
  void versionPublishDownloadAndUsage() throws Exception {
    String[] dev = developerInNewCompany("release@example.com", "Release Co");
    long appId = createMiniApp(dev[0], "Wallet");
    String apiKey = body(call(get("/mini-apps/" + appId), dev[0], null)).get("apiKey").asText();

    long versionId = body(call(post("/versions"), dev[0], Map.of("miniAppId", appId, "displayTitle", "First release",
        "releaseNotes", "Hello", "mode", "PRODUCTION", "email", true, "sms", false, "whatsapp", false, "appPush", true))
        .andExpect(status().isCreated()).andExpect(jsonPath("$.versionNumber").value(1))).get("id").asLong();

    call(post("/versions/" + versionId + "/publish"), dev[0], null).andExpect(status().isBadRequest());
    call(post("/versions/" + versionId + "/builds"), dev[0], null).andExpect(status().isCreated())
        .andExpect(jsonPath("$.status").value("QUEUED"));

    mvc.perform(multipart("/versions/" + versionId + "/package")
            .file(new MockMultipartFile("file", "wallet.zip", "application/zip", new byte[]{'P', 'K', 3, 4}))
            .header("Authorization", "Bearer " + dev[0]))
        .andExpect(status().isOk()).andExpect(jsonPath("$.packageName").value("wallet.zip"));
    mvc.perform(multipart("/versions/" + versionId + "/package")
            .file(new MockMultipartFile("file", "wallet.exe", "application/octet-stream", new byte[]{1}))
            .header("Authorization", "Bearer " + dev[0]))
        .andExpect(status().isUnsupportedMediaType());

    SENT.clear();
    call(post("/versions/" + versionId + "/publish"), dev[0], null).andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("PUBLISHED"));
    assertThat(SENT).anyMatch(s -> s[0].equals("EMAIL") && s[1].equals("release@example.com") && s[2].contains("Wallet"));
    assertThat(SENT).anyMatch(s -> s[0].equals("PUSH"));
    call(put("/versions/" + versionId), dev[0], Map.of("miniAppId", appId, "displayTitle", "x", "mode", "PRODUCTION"))
        .andExpect(status().isConflict());

    // Super app: download (public) and report an open (API key).
    mvc.perform(get("/downloads/" + versionId).param("installId", "install-1")).andExpect(status().isOk());
    call(post("/version-usage").header("X-Api-Key", apiKey), null, Map.of("versionNumber", 1, "installId", "install-1"))
        .andExpect(status().isAccepted());
    call(post("/version-usage").header("X-Api-Key", "bad"), null, Map.of("versionNumber", 1)).andExpect(status().isUnauthorized());

    LocalDate today = LocalDate.now();
    JsonNode report = body(call(get("/version-usage/report").param("year", "" + today.getYear()).param("month", "" + today.getMonthValue()),
        dev[0], null).andExpect(status().isOk()));
    assertThat(report.get("downloads").asLong()).isEqualTo(1);
    assertThat(report.get("opens").asLong()).isEqualTo(1);
    assertThat(report.get("uniqueInstalls").asLong()).isEqualTo(1);
    assertThat(report.get("apps").get(0).get("miniApp").asText()).isEqualTo("Wallet");

    call(get("/dashboard"), dev[0], null).andExpect(status().isOk()).andExpect(jsonPath("$.miniApps").value(1))
        .andExpect(jsonPath("$.publishedVersions").value(1));

    // The public catalogue (no sign-in) lists published mini apps and the latest release, nothing else.
    JsonNode catalogue = body(mvc.perform(get("/public/catalogue")).andExpect(status().isOk()));
    assertThat(catalogue.get("miniApps")).anyMatch(a -> a.get("name").asText().equals("Wallet"));
    assertThat(catalogue.get("miniApps").get(0).has("apiKey")).isFalse();
    assertThat(catalogue.get("latestRelease").get("miniApp").asText()).isEqualTo("Wallet");
  }

  @Test
  void eventsFunnelAndRetention() throws Exception {
    String[] dev = developerInNewCompany("events@example.com", "Events Co");
    long appId = createMiniApp(dev[0], "Marketplace");
    String apiKey = body(call(get("/mini-apps/" + appId), dev[0], null)).get("apiKey").asText();

    List<Map<String, Object>> batch = List.of(
        Map.of("name", "view_item", "installId", "i1", "sessionId", "s1", "screen", "catalog", "properties", Map.of("sku", "A1")),
        Map.of("name", "add_to_cart", "installId", "i1", "sessionId", "s1", "screen", "catalog"),
        Map.of("name", "checkout", "installId", "i1", "sessionId", "s2", "screen", "cart"),
        Map.of("name", "view_item", "installId", "i2", "sessionId", "s9", "screen", "catalog"));
    call(post("/events").header("X-Api-Key", apiKey), null, Map.of("events", batch)).andExpect(status().isAccepted())
        .andExpect(jsonPath("$.accepted").value(4));

    call(get("/events").param("miniAppId", "" + appId).param("name", "view_item"), dev[0], null).andExpect(status().isOk())
        .andExpect(jsonPath("$.totalElements").value(2));
    call(get("/events/names").param("miniAppId", "" + appId), dev[0], null)
        .andExpect(jsonPath("$.names.length()").value(3));

    JsonNode funnel = body(call(get("/events/funnel").param("miniAppId", "" + appId).param("steps", "view_item,add_to_cart,checkout"),
        dev[0], null).andExpect(status().isOk()));
    assertThat(funnel.get(0).get("installs").asLong()).isEqualTo(2);
    assertThat(funnel.get(1).get("installs").asLong()).isEqualTo(1);
    assertThat(funnel.get(2).get("installs").asLong()).isEqualTo(1);
    JsonNode sameSession = body(call(get("/events/funnel").param("miniAppId", "" + appId)
        .param("steps", "view_item,add_to_cart,checkout").param("withinSession", "true"), dev[0], null));
    assertThat(sameSession.get(2).get("installs").asLong()).isZero();

    JsonNode retention = body(call(get("/events/retention").param("miniAppId", "" + appId).param("weeks", "4"), dev[0], null)
        .andExpect(status().isOk()));
    assertThat(retention.get(0).get("installs").asLong()).isEqualTo(2);
    assertThat(retention.get(0).get("retained").get(0).asDouble()).isEqualTo(1.0);
  }

  // ---------- admin content ----------

  @Test
  void messagesTemplatesHolidaysSocialAndContact() throws Exception {
    String admin = admin();

    long templateId = body(call(post("/templates"), admin, Map.of("name", "password-reset", "type", "EMAIL", "subject", "Reset {{firstName}}",
        "content", "Go to {{link}}", "required", true)).andExpect(status().isCreated())).get("id").asLong();
    call(delete("/templates/" + templateId), admin, null).andExpect(status().isConflict());

    long messageId = body(call(post("/messages"), admin, Map.of("title", "Maintenance", "content", "Down at 22:00", "channel", "SMS"))
        .andExpect(status().isCreated())).get("id").asLong();
    call(post("/messages/" + messageId + "/send"), admin, null).andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("SENT"))
        .andExpect(jsonPath("$.recipients").isNumber());
    call(post("/messages/" + messageId + "/send"), admin, null).andExpect(status().isConflict());

    call(post("/holidays"), admin, Map.of("name", "Freedom Day", "date", "2026-04-27", "recurring", true)).andExpect(status().isCreated());
    call(get("/holidays").param("keyword", "freedom"), admin, null).andExpect(jsonPath("$.totalElements").value(1));

    long platformId = body(call(post("/social-medias"), admin, Map.of("name", "LinkedIn", "url", "https://linkedin.com"))
        .andExpect(status().isCreated())).get("id").asLong();
    long postId = body(call(post("/social-media-posts"), admin, Map.of("platformId", platformId, "title", "Launch", "content", "We are live"))
        .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("DRAFT"))).get("id").asLong();
    call(post("/social-media-posts/" + postId + "/publish"), admin, null).andExpect(jsonPath("$.status").value("PUBLISHED"));

    call(post("/contact"), null, Map.of("name", "Lerato", "email", "lerato@example.com", "message", "Tell me more"))
        .andExpect(status().isAccepted());
    call(get("/contact"), admin, null).andExpect(status().isOk()).andExpect(jsonPath("$.content[0].name").value("Lerato"));
  }
}
