package com.bridge360.server;

import jakarta.servlet.http.HttpServletRequest;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public final class Request {
    private final String method;
    private final String path;
    private final HttpServletRequest raw;
    private final byte[] body;
    private final Map<String, String> pathParams = new HashMap<>();

    private Request(String method, String path, HttpServletRequest raw, byte[] body) {
        this.method = method;
        this.path = path;
        this.raw = raw;
        this.body = body;
    }

    public static Request from(HttpServletRequest request) throws IOException {
        return new Request(
                request.getMethod(),
                request.getRequestURI(),
                request,
                request.getInputStream().readAllBytes());
    }

    public String method() { return method; }
    public String path() { return path; }

    public String header(String name) {
        return raw.getHeader(name);
    }

    public String pathParam(String name) {
        return pathParams.get(name);
    }

    public <T> T body(Class<T> type) {
        try {
            T value = Json.MAPPER.readValue(body, type);
            if (value == null) {
                throw new com.bridge360.common.error.BadRequestException("INVALID_JSON", "JSON body must not be null");
            }
            return value;
        } catch (com.bridge360.common.error.BadRequestException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new com.bridge360.common.error.BadRequestException("INVALID_JSON", "Invalid JSON body");
        }
    }

    public RequestContext context() {
        return RequestContext.from(this);
    }

    void setPathParams(Map<String, String> params) {
        pathParams.putAll(params);
    }
}
