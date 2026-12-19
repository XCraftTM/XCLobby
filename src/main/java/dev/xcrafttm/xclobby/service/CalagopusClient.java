package dev.xcrafttm.xclobby.service;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.xcrafttm.xclobby.model.ServerPowerState;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

public final class CalagopusClient {

    public record PowerResult(boolean success, int statusCode, String error) {
    }

    private final String baseUrl;
    private final String apiKey;
    private final Duration requestTimeout;
    private final HttpClient httpClient;

    public CalagopusClient(String panelUrl, String apiKey, long requestTimeoutMs) {
        this.baseUrl = normalizeBaseUrl(panelUrl);
        this.apiKey = apiKey != null ? apiKey.trim() : "";
        this.requestTimeout = Duration.ofMillis(Math.max(1000L, requestTimeoutMs));
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(this.requestTimeout)
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    }

    public boolean isConfigured() {
        return !this.baseUrl.isEmpty() && !this.apiKey.isEmpty();
    }

    public CompletableFuture<ServerPowerState> fetchState(String serverId) {
        if (!this.isConfigured() || serverId == null || serverId.isBlank()) {
            return CompletableFuture.completedFuture(ServerPowerState.UNKNOWN);
        }

        String encodedId = URLEncoder.encode(serverId.trim(), StandardCharsets.UTF_8);
        URI uri = URI.create(this.baseUrl + "/api/client/servers/" + encodedId + "/resources");
        HttpRequest request = HttpRequest.newBuilder(uri)
            .timeout(this.requestTimeout)
            .header("Authorization", "Bearer " + this.apiKey)
            .header("Accept", "application/json")
            .GET()
            .build();

        return this.httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
            .thenApply(response -> {
                if (response.statusCode() < 200 || response.statusCode() >= 300) {
                    return ServerPowerState.UNKNOWN;
                }
                return parseStateResponse(response.body());
            })
            .exceptionally(ex -> ServerPowerState.UNKNOWN);
    }

    public CompletableFuture<PowerResult> sendPowerAction(String serverId, String action) {
        if (!this.isConfigured()) {
            return CompletableFuture.completedFuture(new PowerResult(false, 0, "Calagopus API not configured"));
        }
        if (serverId == null || serverId.isBlank()) {
            return CompletableFuture.completedFuture(new PowerResult(false, 0, "Missing Calagopus server ID"));
        }

        String encodedId = URLEncoder.encode(serverId.trim(), StandardCharsets.UTF_8);
        URI uri = URI.create(this.baseUrl + "/api/client/servers/" + encodedId + "/power");
        JsonObject payload = new JsonObject();
        payload.addProperty("action", action);

        HttpRequest request = HttpRequest.newBuilder(uri)
            .timeout(this.requestTimeout)
            .header("Authorization", "Bearer " + this.apiKey)
            .header("Accept", "application/json")
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(payload.toString(), StandardCharsets.UTF_8))
            .build();

        return this.httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
            .thenApply(response -> {
                int code = response.statusCode();
                if (code >= 200 && code < 300) {
                    return new PowerResult(true, code, "");
                }
                return new PowerResult(false, code, extractErrorMessage(response.body(), code));
            })
            .exceptionally(ex -> new PowerResult(false, 0, ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage()));
    }

    static ServerPowerState parseStateResponse(String body) {
        if (body == null || body.isBlank()) {
            return ServerPowerState.UNKNOWN;
        }
        try {
            JsonElement parsed = JsonParser.parseString(body);
            if (!parsed.isJsonObject()) {
                return ServerPowerState.UNKNOWN;
            }
            JsonObject root = parsed.getAsJsonObject();

            // Calagopus native format: { "resources": { "state": "running", ... } }
            if (root.has("resources") && root.get("resources").isJsonObject()) {
                JsonObject resources = root.getAsJsonObject("resources");
                if (resources.has("state") && resources.get("state").isJsonPrimitive()) {
                    return ServerPowerState.fromApiValue(resources.get("state").getAsString());
                }
            }

            // Pterodactyl / Pelican fallback: { "attributes": { "current_state": "running", ... } }
            if (root.has("attributes") && root.get("attributes").isJsonObject()) {
                JsonObject attributes = root.getAsJsonObject("attributes");
                if (attributes.has("current_state") && attributes.get("current_state").isJsonPrimitive()) {
                    return ServerPowerState.fromApiValue(attributes.get("current_state").getAsString());
                }
            }

            if (root.has("state") && root.get("state").isJsonPrimitive()) {
                return ServerPowerState.fromApiValue(root.get("state").getAsString());
            }
        } catch (RuntimeException ignored) {
            return ServerPowerState.UNKNOWN;
        }
        return ServerPowerState.UNKNOWN;
    }

    private static String extractErrorMessage(String body, int statusCode) {
        if (body != null && !body.isBlank()) {
            try {
                JsonElement parsed = JsonParser.parseString(body);
                if (parsed.isJsonObject()) {
                    JsonObject obj = parsed.getAsJsonObject();
                    if (obj.has("errors") && obj.get("errors").isJsonArray() && !obj.getAsJsonArray("errors").isEmpty()) {
                        JsonElement first = obj.getAsJsonArray("errors").get(0);
                        if (first.isJsonPrimitive()) {
                            return first.getAsString();
                        }
                        if (first.isJsonObject() && first.getAsJsonObject().has("detail")) {
                            return first.getAsJsonObject().get("detail").getAsString();
                        }
                    }
                    if (obj.has("error") && obj.get("error").isJsonPrimitive()) {
                        return obj.get("error").getAsString();
                    }
                    if (obj.has("message") && obj.get("message").isJsonPrimitive()) {
                        return obj.get("message").getAsString();
                    }
                }
            } catch (RuntimeException ignored) {
                // Fall through to HTTP status code.
            }
        }
        return "HTTP " + statusCode;
    }

    private static String normalizeBaseUrl(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }
}
