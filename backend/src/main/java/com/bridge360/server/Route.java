package com.bridge360.server;

record Route(String method, String[] segments, Handler handler) {
}
