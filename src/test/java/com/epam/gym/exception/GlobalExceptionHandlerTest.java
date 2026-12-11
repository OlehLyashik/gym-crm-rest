package com.epam.gym.exception;

import com.epam.gym.dto.response.ErrorResponse;
import com.epam.gym.filter.TransactionLoggingFilter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    void shouldMapExceptionsToExpectedHttpStatusesAndIncludeTransactionId() {
        MDC.put(TransactionLoggingFilter.MDC_KEY, "tx-12345");

        ResponseEntity<ErrorResponse> authResp = handler.handleAuthentication(new AuthenticationException("Bad creds"));
        assertEquals(HttpStatus.UNAUTHORIZED, authResp.getStatusCode());
        assertNotNull(authResp.getBody());
        assertEquals("tx-12345", authResp.getBody().transactionId());

        ResponseEntity<ErrorResponse> accessResp = handler.handleAccessDenied(new AccessDeniedException("Forbidden"));
        assertEquals(HttpStatus.FORBIDDEN, accessResp.getStatusCode());

        ResponseEntity<ErrorResponse> notFoundResp = handler.handleNotFound(new EntityNotFoundException("Missing"));
        assertEquals(HttpStatus.NOT_FOUND, notFoundResp.getStatusCode());

        ResponseEntity<ErrorResponse> badReqResp = handler.handleBusinessValidation(new ValidationException("Invalid input"));
        assertEquals(HttpStatus.BAD_REQUEST, badReqResp.getStatusCode());

        ResponseEntity<ErrorResponse> genericResp = handler.handleGeneric(new RuntimeException("Boom"));
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, genericResp.getStatusCode());
        assertEquals("Internal server error", genericResp.getBody().message());
    }

    @Test
    void shouldHandleMissingMdcAndValidationExceptions() {
        ResponseEntity<ErrorResponse> authResp = handler.handleAuthentication(new AuthenticationException("No tx"));
        assertEquals(HttpStatus.UNAUTHORIZED, authResp.getStatusCode());
        assertNotNull(authResp.getBody());

        ResponseEntity<ErrorResponse> validationResp = handler.handleBusinessValidation(new ValidationException("Bad data"));
        assertEquals(HttpStatus.BAD_REQUEST, validationResp.getStatusCode());
        assertNotNull(validationResp.getBody());
        assertEquals("Bad data", validationResp.getBody().message());
    }
}