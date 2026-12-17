package com.bridge360.server;

import com.bridge360.common.error.NotFoundException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class Router {
    private final Map<String, List<Route>> routes = new HashMap<>();

    public void add(String method, String pattern, Handler handler) {
        routes.computeIfAbsent(method.toUpperCase(), key -> new ArrayList<>())
                .add(new Route(method.toUpperCase(), split(pattern), handler));
    }

    public Response handle(Request request) throws Exception {
        RouteMatch match = find(request.method(), request.path());
        if (match == null) {
            throw new NotFoundException("NOT_FOUND", "Route not found: " + request.method() + " " + request.path());
        }
        request.setPathParams(match.params());
        return match.route().handler().handle(request);
    }

    private RouteMatch find(String method, String path) {
        List<Route> candidates = routes.getOrDefault(method.toUpperCase(), List.of());
        String[] actual = split(path);
        for (Route route : candidates) {
            if (route.segments().length != actual.length) {
                continue;
            }
            Map<String, String> params = new HashMap<>();
            boolean matched = true;
            for (int index = 0; index < actual.length; index++) {
                String pattern = route.segments()[index];
                if (pattern.startsWith("{") && pattern.endsWith("}")) {
                    params.put(pattern.substring(1, pattern.length() - 1), actual[index]);
                } else if (!pattern.equals(actual[index])) {
                    matched = false;
                    break;
                }
            }
            if (matched) {
                return new RouteMatch(route, params);
            }
        }
        return null;
    }

    private static String[] split(String path) {
        String normalized = path == null ? "" : path.trim();
        if (normalized.startsWith("/")) {
            normalized = normalized.substring(1);
        }
        if (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized.isEmpty() ? new String[0] : normalized.split("/");
    }
}
