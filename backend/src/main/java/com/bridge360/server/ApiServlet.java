package com.bridge360.server;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

public class ApiServlet extends HttpServlet {
    private final Router router;

    public ApiServlet(Router router) {
        this.router = router;
    }

    @Override
    protected void service(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            Request apiRequest = Request.from(request);
            Response apiResponse = router.handle(apiRequest);
            response.setStatus(apiResponse.status());
            if (apiResponse.contentType() != null) {
                response.setContentType(apiResponse.contentType());
                response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            }
            response.getOutputStream().write(apiResponse.body());
        } catch (Exception exception) {
            ErrorHandler.write(response, exception);
        }
    }
}
