package com.bridge360.support;

import com.bridge360.server.Json;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public final class HttpClientHelper {
    private final String baseUrl;
    private final HttpClient client = HttpClient.newHttpClient();

    public HttpClientHelper(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public HttpResult get(String path, String role, Long companyId) {
        return send("GET", path, role, companyId, null);
    }

    public HttpResult post(String path, String role, Long companyId, Object body) {
        return send("POST", path, role, companyId, body);
    }

    public HttpResult patch(String path, String role, Long companyId, Object body) {
        return send("PATCH", path, role, companyId, body);
    }

    private HttpResult send(String method, String path, String role, Long companyId, Object body) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + path))
                    .header("X-Role", role);
            if (companyId != null) {
                builder.header("X-Company-Id", companyId.toString());
            }
            if (body == null) {
                builder.method(method, HttpRequest.BodyPublishers.noBody());
            } else {
                builder.header("Content-Type", "application/json");
                builder.method(method, HttpRequest.BodyPublishers.ofString(Json.MAPPER.writeValueAsString(body)));
            }
            HttpResponse<String> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            return new HttpResult(response.statusCode(), response.body());
        } catch (Exception exception) {
            throw new IllegalStateException("HTTP call failed: " + method + " " + path, exception);
        }
    }

    public record HttpResult(int status, String body) {
        public <T> T json(Class<T> type) {
            try {
                return Json.MAPPER.readValue(body, type);
            } catch (Exception exception) {
                throw new IllegalStateException("Cannot parse JSON: " + body, exception);
            }
        }
    }
}