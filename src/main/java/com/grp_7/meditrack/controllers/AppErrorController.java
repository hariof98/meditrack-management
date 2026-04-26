package com.grp_7.meditrack.controllers;

import com.grp_7.meditrack.dto.ErrorResponse;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
public class AppErrorController implements ErrorController {

    @RequestMapping(value = "/error", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ErrorResponse> handleError(HttpServletRequest request) {
        Object statusCode = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        HttpStatus status = resolveStatus(statusCode);
        String path = resolvePath(request);

        ErrorResponse errorResponse = new ErrorResponse(
                Instant.now().toString(),
                status.value(),
                status.getReasonPhrase(),
                buildMessage(status),
                path
        );
        return ResponseEntity.status(status).body(errorResponse);
    }

    private HttpStatus resolveStatus(Object statusCode) {
        if (statusCode instanceof Integer code) {
            HttpStatus resolvedStatus = HttpStatus.resolve(code);
            if (resolvedStatus != null) {
                return resolvedStatus;
            }
        }
        return HttpStatus.INTERNAL_SERVER_ERROR;
    }

    private String resolvePath(HttpServletRequest request) {
        Object errorPath = request.getAttribute(RequestDispatcher.ERROR_REQUEST_URI);
        if (errorPath instanceof String path && !path.isBlank()) {
            return path;
        }
        return request.getRequestURI();
    }

    private String buildMessage(HttpStatus status) {
        if (status == HttpStatus.NOT_FOUND) {
            return "Endpoint not found";
        }
        return "An unexpected error occurred";
    }
}
