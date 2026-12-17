package com.bridge360.server;

import java.util.Map;

record RouteMatch(Route route, Map<String, String> params) {
}
