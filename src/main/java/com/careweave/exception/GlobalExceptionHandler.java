package com.careweave.exception;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.Map;

@Slf4j
@ControllerAdvice
public class GlobalExceptionHandler {

    private boolean isApiRequest(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String accept = request.getHeader("Accept");
        return (uri != null && uri.startsWith("/api/")) ||
               (accept != null && accept.contains("application/json"));
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public Object handleNotFound(ResourceNotFoundException ex, HttpServletRequest request) {
        if (isApiRequest(request)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Not Found", "message", ex.getMessage()));
        }
        return errorView("error/404", HttpStatus.NOT_FOUND, 404, "Record Not Found", ex.getMessage());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public Object handleStaticNotFound(NoResourceFoundException ex, HttpServletRequest request) {
        if (isApiRequest(request)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Not Found", "message", "Resource not found"));
        }
        return errorView("error/404", HttpStatus.NOT_FOUND, 404, "Page Not Found",
                "The page you requested could not be found.");
    }

    @ExceptionHandler({WorkspaceAccessException.class, AccessDeniedException.class})
    public Object handleAccessDenied(Exception ex, HttpServletRequest request) {
        log.warn("Access denied on {}: {}", request.getRequestURI(), ex.getMessage());
        if (isApiRequest(request)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Forbidden", "message", ex.getMessage()));
        }
        return errorView("error/403", HttpStatus.FORBIDDEN, 403, "Access Restricted", ex.getMessage());
    }

    @ExceptionHandler(BusinessValidationException.class)
    public Object handleBusinessValidation(BusinessValidationException ex, HttpServletRequest request) {
        if (isApiRequest(request)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Validation Error", "message", ex.getMessage()));
        }
        return errorView("error/error", HttpStatus.BAD_REQUEST, 400,
                "Action Could Not Be Completed", ex.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public Object handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("Unhandled error on {}", request.getRequestURI(), ex);
        if (isApiRequest(request)) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Server Error", "message", "An unexpected error occurred."));
        }
        return errorView("error/500", HttpStatus.INTERNAL_SERVER_ERROR, 500, "Something Went Wrong",
                "We encountered an unexpected issue. Please try again or return to your dashboard.");
    }

    private ModelAndView errorView(String viewName, HttpStatus status, int code, String title, String message) {
        ModelAndView mav = new ModelAndView(viewName, status);
        mav.addObject("statusCode", code);
        mav.addObject("errorTitle", title);
        mav.addObject("errorMessage", message);
        return mav;
    }
}
