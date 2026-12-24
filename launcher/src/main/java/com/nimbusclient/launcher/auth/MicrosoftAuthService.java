package com.nimbusclient.launcher.auth;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.nimbusclient.common.config.GameProfile;
import com.nimbusclient.launcher.model.Account;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.function.Consumer;

/**
 * Implements the real, standard Microsoft -&gt; Xbox Live -&gt; XSTS -&gt;
 * Minecraft Services login chain that every third-party launcher uses (this
 * is Mojang/Microsoft's documented replacement for the old Mojang-account
 * login, in place since 2020-2021). Nothing here is a bypass of anything -
 * it's the same public OAuth2 device-code flow a user could complete by
 * hand, automated and chained through to a Minecraft session.
 * <p>
 * <b>You need your own Azure AD application (client) ID for this to work.</b>
 * Microsoft requires every application integrating their sign-in to register
 * one (it's free, takes a few minutes, and only needs the
 * "https://aka.ms/mcdevguide"-documented public-client device-code flow
 * enabled) - see BUILD.md. There is no client ID this project could ship
 * that would work out of the box for every user: a shared ID isn't
 * something Microsoft supports and would break unpredictably.
 */
public final class MicrosoftAuthService {

    private static final String DEVICE_CODE_URL = "https://login.microsoftonline.com/consumers/oauth2/v2.0/devicecode";
    private static final String TOKEN_URL = "https://login.microsoftonline.com/consumers/oauth2/v2.0/token";
    private static final String XBL_AUTH_URL = "https://user.auth.xboxlive.com/user/authenticate";
    private static final String XSTS_AUTH_URL = "https://xsts.auth.xboxlive.com/xsts/authorize";
    private static final String MC_LOGIN_URL = "https://api.minecraftservices.com/authentication/login_with_xbox";
    private static final String MC_PROFILE_URL = "https://api.minecraftservices.com/minecraft/profile";
    private static final String SCOPE = "XboxLive.signin offline_access";

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    public record DeviceCodeInfo(String deviceCode, String userCode, String verificationUri, int intervalSeconds, int expiresInSeconds) {
    }

    public record AuthSession(Account account, String minecraftAccessToken) {
    }

    public static class AuthException extends Exception {
        public AuthException(String message) {
            super(message);
        }

        public AuthException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /** Step 1: ask Microsoft for a device code + the short code the user types at the verification URL. */
    public DeviceCodeInfo requestDeviceCode(String clientId) throws AuthException {
        String body = form("client_id", clientId, "scope", SCOPE);
        JsonObject json = postForm(DEVICE_CODE_URL, body);
        return new DeviceCodeInfo(
                json.get("device_code").getAsString(),
                json.get("user_code").getAsString(),
                json.get("verification_uri").getAsString(),
                json.has("interval") ? json.get("interval").getAsInt() : 5,
                json.has("expires_in") ? json.get("expires_in").getAsInt() : 900
        );
    }

    /**
     * Step 2: poll the token endpoint until the user finishes signing in at
     * {@code verification_uri} (or the code expires / they decline).
     * {@code onWaiting} is called once per poll so the UI can show a spinner.
     */
    public String[] pollForToken(String clientId, DeviceCodeInfo device, Consumer<Integer> onWaiting) throws AuthException {
        long deadline = System.currentTimeMillis() + device.expiresInSeconds() * 1000L;
        int elapsed = 0;
        while (System.currentTimeMillis() < deadline) {
            sleep(device.intervalSeconds());
            elapsed += device.intervalSeconds();
            onWaiting.accept(elapsed);

            String body = form(
                    "grant_type", "urn:ietf:params:oauth:grant-type:device_code",
                    "client_id", clientId,
                    "device_code", device.deviceCode()
            );
            try {
                JsonObject json = postForm(TOKEN_URL, body);
                if (json.has("access_token")) {
                    return new String[]{json.get("access_token").getAsString(), json.get("refresh_token").getAsString()};
                }
            } catch (AuthException pending) {
                // authorization_pending / slow_down are expected while the user hasn't finished yet;
                // postForm() throws for any non-2xx, so we just keep polling unless we've timed out.
                if (!pending.getMessage().contains("authorization_pending") && !pending.getMessage().contains("slow_down")) {
                    throw pending;
                }
            }
        }
        throw new AuthException("Device code expired before sign-in completed. Please try again.");
    }

    /** Silent re-auth using a previously stored refresh token - no browser step needed. */
    public String[] refreshAccessToken(String clientId, String refreshToken) throws AuthException {
        String body = form(
                "grant_type", "refresh_token",
                "client_id", clientId,
                "refresh_token", refreshToken,
                "scope", SCOPE
        );
        JsonObject json = postForm(TOKEN_URL, body);
        return new String[]{json.get("access_token").getAsString(), json.get("refresh_token").getAsString()};
    }

    /** Runs steps 3-6 (Xbox Live -> XSTS -> Minecraft -> profile) given a Microsoft access token from either flow above. */
    public AuthSession completeLoginChain(String microsoftAccessToken, String microsoftRefreshToken) throws AuthException {
        JsonObject xblRequest = new JsonObject();
        JsonObject xblProperties = new JsonObject();
        xblProperties.addProperty("AuthMethod", "RPS");
        xblProperties.addProperty("SiteName", "user.auth.xboxlive.com");
        xblProperties.addProperty("RpsTicket", "d=" + microsoftAccessToken);
        xblRequest.add("Properties", xblProperties);
        xblRequest.addProperty("RelyingParty", "http://auth.xboxlive.com");
        xblRequest.addProperty("TokenType", "JWT");
        JsonObject xblResponse = postJson(XBL_AUTH_URL, xblRequest, null);
        String xblToken = xblResponse.get("Token").getAsString();
        String userHash = xblResponse.getAsJsonObject("DisplayClaims").getAsJsonArray("xui")
                .get(0).getAsJsonObject().get("uhs").getAsString();

        JsonObject xstsRequest = new JsonObject();
        JsonObject xstsProperties = new JsonObject();
        xstsProperties.addProperty("SandboxId", "RETAIL");
        com.google.gson.JsonArray userTokens = new com.google.gson.JsonArray();
        userTokens.add(xblToken);
        xstsProperties.add("UserTokens", userTokens);
        xstsRequest.add("Properties", xstsProperties);
        xstsRequest.addProperty("RelyingParty", "rp://api.minecraftservices.com/");
        xstsRequest.addProperty("TokenType", "JWT");
        JsonObject xstsResponse;
        try {
            xstsResponse = postJson(XSTS_AUTH_URL, xstsRequest, null);
        } catch (AuthException e) {
            throw translateXstsError(e);
        }
        String xstsToken = xstsResponse.get("Token").getAsString();

        JsonObject mcLoginRequest = new JsonObject();
        mcLoginRequest.addProperty("identityToken", "XBL3.0 x=" + userHash + ";" + xstsToken);
        JsonObject mcLoginResponse = postJson(MC_LOGIN_URL, mcLoginRequest, null);
        String minecraftAccessToken = mcLoginResponse.get("access_token").getAsString();

        GameProfile profile = fetchProfile(minecraftAccessToken);

        Account account = new Account();
        account.minecraftUuid = profile.minecraftUuid;
        account.username = profile.username;
        account.skinUrl = profile.skinUrl;
        account.microsoftRefreshToken = microsoftRefreshToken;

        return new AuthSession(account, minecraftAccessToken);
    }

    private GameProfile fetchProfile(String minecraftAccessToken) throws AuthException {
        JsonObject json = getJson(MC_PROFILE_URL, minecraftAccessToken);
        if (json.has("error") || !json.has("id")) {
            throw new AuthException("This Microsoft account doesn't own Minecraft (no Java Edition profile found).");
        }
        String uuid = json.get("id").getAsString();
        String name = json.get("name").getAsString();
        String skinUrl = null;
        if (json.has("skins") && json.getAsJsonArray("skins").size() > 0) {
            skinUrl = json.getAsJsonArray("skins").get(0).getAsJsonObject().get("url").getAsString();
        }
        return new GameProfile(uuid, name, skinUrl);
    }

    private AuthException translateXstsError(AuthException original) {
        String message = original.getMessage();
        if (message != null && message.contains("2148916233")) {
            return new AuthException("This Microsoft account has no Xbox Live profile. Sign in at xbox.com once to create one, then try again.");
        }
        if (message != null && message.contains("2148916238")) {
            return new AuthException("This account belongs to someone under 18 and needs to be added to a Microsoft Family group before it can sign in here.");
        }
        return original;
    }

    // ----------------------------------------------------------------
    // HTTP helpers
    // ----------------------------------------------------------------

    private JsonObject postForm(String url, String formBody) throws AuthException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(20))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(formBody, StandardCharsets.UTF_8))
                .build();
        return send(request);
    }

    private JsonObject postJson(String url, JsonObject body, String bearerToken) throws AuthException {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(20))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8));
        if (bearerToken != null) {
            builder.header("Authorization", "Bearer " + bearerToken);
        }
        return send(builder.build());
    }

    private JsonObject getJson(String url, String bearerToken) throws AuthException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(20))
                .header("Accept", "application/json")
                .header("Authorization", "Bearer " + bearerToken)
                .GET()
                .build();
        return send(request);
    }

    private JsonObject send(HttpRequest request) throws AuthException {
        try {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            String bodyText = response.body();
            JsonObject json = bodyText != null && !bodyText.isBlank()
                    ? JsonParser.parseString(bodyText).getAsJsonObject()
                    : new JsonObject();
            if (response.statusCode() / 100 != 2) {
                String error = json.has("error") ? json.get("error").getAsString()
                        : json.has("Message") ? json.get("Message").getAsString()
                        : "HTTP " + response.statusCode();
                String xErr = json.has("XErr") ? " (XErr " + json.get("XErr").getAsString() + ")" : "";
                throw new AuthException(error + xErr);
            }
            return json;
        } catch (HttpTimeoutException e) {
            throw new AuthException("Request to " + request.uri().getHost() + " timed out.", e);
        } catch (IOException | InterruptedException e) {
            throw new AuthException("Network error talking to " + request.uri().getHost() + ": " + e.getMessage(), e);
        } catch (RuntimeException e) {
            throw new AuthException("Unexpected response from " + request.uri().getHost(), e);
        }
    }

    private static String form(String... kv) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < kv.length; i += 2) {
            if (i > 0) {
                sb.append('&');
            }
            sb.append(java.net.URLEncoder.encode(kv[i], StandardCharsets.UTF_8))
                    .append('=')
                    .append(java.net.URLEncoder.encode(kv[i + 1], StandardCharsets.UTF_8));
        }
        return sb.toString();
    }

    private static void sleep(int seconds) {
        try {
            Thread.sleep(seconds * 1000L);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
