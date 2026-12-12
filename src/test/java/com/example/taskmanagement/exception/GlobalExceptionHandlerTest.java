
package com.example.taskmanagement.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.core.MethodParameter;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.http.converter.HttpMessageNotReadableException;

import java.lang.reflect.Method;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
    }

    // 1. RESOURCE NOT FOUND
    @Test
    void handleNotFound_ShouldReturn404() {

        ResourceNotFoundException exception =
                new ResourceNotFoundException("User not found");

        ResponseEntity<Map<String, Object>> response =
                handler.handleNotFound(exception);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals(404, response.getBody().get("status"));
        assertEquals("User not found", response.getBody().get("message"));
        assertNotNull(response.getBody().get("timestamp"));
    }

    // 2. DUPLICATE RESOURCE
    @Test
    void handleConflict_ShouldReturn409_ForDuplicateResource() {

        DuplicateResourceException exception =
                new DuplicateResourceException("Email already exists");

        ResponseEntity<Map<String, Object>> response =
                handler.handleConflict(exception);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals(409, response.getBody().get("status"));
        assertEquals("Email already exists", response.getBody().get("message"));
    }

    // 3. BUSINESS RULE EXCEPTION
    @Test
    void handleConflict_ShouldReturn409_ForBusinessRuleException() {

        BusinessRuleException exception =
                new BusinessRuleException("Cannot delete user");

        ResponseEntity<Map<String, Object>> response =
                handler.handleConflict(exception);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("Cannot delete user", response.getBody().get("message"));
    }

    // 4. DATABASE INTEGRITY EXCEPTION
    @Test
    void handleConflict_ShouldReturn409_ForDataIntegrityViolation() {

        DataIntegrityViolationException exception =
                new DataIntegrityViolationException("Database constraint violation");

        ResponseEntity<Map<String, Object>> response =
                handler.handleConflict(exception);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("Database constraint violation",
                response.getBody().get("message"));
    }

    // Helper method for validation exception
    private MethodParameter getMethodParameter() throws NoSuchMethodException {

        Method method = getClass().getDeclaredMethod(
                "sampleMethod", String.class);

        return new MethodParameter(method, 0);
    }

    private void sampleMethod(String value) {
        // Used only to create MethodParameter for testing.
    }

    // 5. VALIDATION ERRORS PRESENT
    @Test
    void handleValidation_ShouldReturn400_WithFieldErrors() throws Exception {

        Object target = new Object();

        BindingResult bindingResult =
                new BeanPropertyBindingResult(target, "request");

        bindingResult.addError(
                new FieldError("request", "name", "Name is required"));

        bindingResult.addError(
                new FieldError("request", "email", "Invalid email"));

        MethodArgumentNotValidException exception =
                new MethodArgumentNotValidException(
                        getMethodParameter(), bindingResult);

        ResponseEntity<Map<String, Object>> response =
                handler.handleValidation(exception);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(400, response.getBody().get("status"));
        assertEquals("Validation failed", response.getBody().get("message"));

        Map<String, String> errors =
                (Map<String, String>) response.getBody().get("validationErrors");

        assertNotNull(errors);
        assertEquals(2, errors.size());
        assertEquals("Name is required", errors.get("name"));
        assertEquals("Invalid email", errors.get("email"));
    }

    // 6. VALIDATION ERRORS EMPTY
    @Test
    void handleValidation_ShouldNotIncludeValidationErrors_WhenEmpty()
            throws Exception {

        Object target = new Object();

        BindingResult bindingResult =
                new BeanPropertyBindingResult(target, "request");

        MethodArgumentNotValidException exception =
                new MethodArgumentNotValidException(
                        getMethodParameter(), bindingResult);

        ResponseEntity<Map<String, Object>> response =
                handler.handleValidation(exception);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Validation failed", response.getBody().get("message"));
        assertFalse(response.getBody().containsKey("validationErrors"));
    }

    // 7. INVALID JSON
    @Test
    void handleBadJson_ShouldReturn400() {

        HttpMessageNotReadableException exception =
                new HttpMessageNotReadableException(
                        "Invalid JSON", (HttpInputMessage) null);

        ResponseEntity<Map<String, Object>> response =
                handler.handleBadJson(exception);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(400, response.getBody().get("status"));
        assertTrue(response.getBody().get("message").toString()
                .contains("Invalid request body"));
    }

    // 8. INVALID PARAMETER TYPE
    @Test
    void handleTypeMismatch_ShouldReturn400() {

        MethodArgumentTypeMismatchException exception =
                new MethodArgumentTypeMismatchException(
                        "abc", Long.class, "id", null, null);

        ResponseEntity<Map<String, Object>> response =
                handler.handleTypeMismatch(exception);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(400, response.getBody().get("status"));
        assertEquals("Invalid value 'abc' for parameter 'id'",
                response.getBody().get("message"));
    }

    // 9. GENERIC EXCEPTION
    @Test
    void handleGeneric_ShouldReturn500() {

        Exception exception = new Exception("Unexpected error");

        ResponseEntity<Map<String, Object>> response =
                handler.handleGeneric(exception);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR,
                response.getStatusCode());

        assertEquals(500, response.getBody().get("status"));

        assertEquals("An unexpected error occurred",
                response.getBody().get("message"));
    }
}
