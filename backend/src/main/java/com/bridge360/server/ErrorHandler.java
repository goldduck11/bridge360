package com.bridge360.server;

import com.bridge360.common.error.ApiException;
import com.bridge360.common.error.ErrorResponse;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

public final class ErrorHandler {
    private ErrorHandler() {}

    public static void write(HttpServletResponse response, Exception exception) throws IOException {
        int status;
        String code;
        String message;
        if (exception instanceof ApiException apiException) {
            status = apiException.status();
            code = apiException.code();
            message = apiException.getMessage();
        } else {
            status = 500;
            code = "INTERNAL_ERROR";
            message = "Internal server error";
            exception.printStackTrace();
        }
        JsonResponse.send(response, status, new ErrorResponse(code, message, null));
    }
}
