package com.bridge360.server;

import java.nio.charset.StandardCharsets;

public record Response(int status, String contentType, byte[] body) {
    public static Response json(int status, Object value) {
        try {
            return new Response(status, "application/json", Json.MAPPER.writeValueAsBytes(value));
        } catch (Exception exception) {
            throw new IllegalStateException("Cannot serialize JSON", exception);
        }
    }

    public static Response text(int status, String value, String contentType) {
        return new Response(status, contentType, value.getBytes(StandardCharsets.UTF_8));
    }
}
