package com.companion.server.oauth;

import com.companion.server.api.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class OAuthRemoteClient {
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();

    public OAuthRemoteClient(ObjectMapper objectMapper) { this.objectMapper = objectMapper; }

    public OAuthRemoteProfile exchange(OAuthProviderConfig config, String code, String redirectUri) {
        OAuthProvider provider = config.provider();
        Map<String, String> form = new LinkedHashMap<>();
        form.put("grant_type", "authorization_code");
        form.put("code", code);
        form.put("client_id", config.clientId());
        form.put("client_secret", config.clientSecret());
        form.put("redirect_uri", redirectUri);
        JsonNode token = requestJson(HttpRequest.newBuilder(URI.create(provider.tokenUrl()))
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/json")
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form(form))).build(), provider.displayName() + " 换取授权令牌失败");
        String accessToken = text(token, "access_token");
        if (!StringUtils.hasText(accessToken)) throw new ApiException(provider.displayName() + " 未返回有效授权令牌");

        String userUrl = provider.userInfoUrl();
        HttpRequest.Builder userRequest;
        if (provider == OAuthProvider.GITEE) {
            userRequest = HttpRequest.newBuilder(URI.create(userUrl + "?access_token=" + encode(accessToken)));
        } else {
            userRequest = HttpRequest.newBuilder(URI.create(userUrl)).header("Authorization", "Bearer " + accessToken);
        }
        JsonNode profile = requestJson(userRequest.timeout(Duration.ofSeconds(15)).header("Accept", "application/json").GET().build(),
                provider.displayName() + " 用户资料读取失败");
        return mapProfile(provider, profile, accessToken);
    }

    private OAuthRemoteProfile mapProfile(OAuthProvider provider, JsonNode profile, String accessToken) {
        String id = provider == OAuthProvider.GOOGLE ? text(profile, "sub") : text(profile, "id");
        String username = switch (provider) {
            case GITHUB, GITEE -> first(text(profile, "login"), text(profile, "name"));
            case GOOGLE -> first(text(profile, "name"), localPart(text(profile, "email")));
            case LINUX_DO -> first(text(profile, "username"), text(profile, "name"));
        };
        String email = text(profile, "email");
        String avatar = switch (provider) {
            case GITHUB, GITEE -> text(profile, "avatar_url");
            case GOOGLE -> text(profile, "picture");
            case LINUX_DO -> linuxDoAvatar(text(profile, "avatar_template"));
        };
        if (provider == OAuthProvider.GITHUB && !StringUtils.hasText(email)) email = githubPrimaryEmail(accessToken);
        if (!StringUtils.hasText(id) || !StringUtils.hasText(username)) {
            throw new ApiException(provider.displayName() + " 返回的用户资料不完整");
        }
        return new OAuthRemoteProfile(id, username, email, avatar);
    }

    private String githubPrimaryEmail(String accessToken) {
        try {
            JsonNode emails = requestJson(HttpRequest.newBuilder(URI.create("https://api.github.com/user/emails"))
                    .timeout(Duration.ofSeconds(15)).header("Authorization", "Bearer " + accessToken)
                    .header("Accept", "application/vnd.github+json").GET().build(), "GitHub 邮箱读取失败");
            if (emails.isArray()) {
                for (JsonNode email : emails) if (email.path("primary").asBoolean() && email.path("verified").asBoolean()) return text(email, "email");
                for (JsonNode email : emails) if (email.path("verified").asBoolean()) return text(email, "email");
            }
        } catch (ApiException ignored) {
            // 邮箱仍可由用户在首次注册时自行填写并验证。
        }
        return "";
    }

    private JsonNode requestJson(HttpRequest request, String failureMessage) {
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) throw new ApiException(failureMessage + "（HTTP " + response.statusCode() + "）");
            JsonNode json = objectMapper.readTree(response.body());
            if (json.hasNonNull("error")) throw new ApiException(failureMessage + "：" + first(text(json, "error_description"), text(json, "error")));
            return json;
        } catch (ApiException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new ApiException(failureMessage + "，请稍后重试");
        }
    }

    private static String linuxDoAvatar(String template) {
        if (!StringUtils.hasText(template)) return "";
        String value = template.replace("{size}", "256");
        if (value.startsWith("//")) return "https:" + value;
        if (value.startsWith("/")) return "https://linux.do" + value;
        return value;
    }
    private static String form(Map<String, String> values) { return values.entrySet().stream().map(item -> encode(item.getKey()) + "=" + encode(item.getValue())).reduce((a, b) -> a + "&" + b).orElse(""); }
    private static String encode(String value) { return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8); }
    private static String text(JsonNode node, String field) { JsonNode value = node == null ? null : node.get(field); return value == null || value.isNull() ? "" : value.asText("").trim(); }
    private static String first(String first, String second) { return StringUtils.hasText(first) ? first : second; }
    private static String localPart(String email) { int at = email.indexOf('@'); return at > 0 ? email.substring(0, at) : email; }
}
