package com.bridge360.module;

import com.bridge360.server.AppContext;
import com.bridge360.server.Router;

public interface Module {
    void register(Router router, AppContext context);
}
