package com.bridge360.server;

@FunctionalInterface
public interface Handler {
    Response handle(Request request) throws Exception;
}
