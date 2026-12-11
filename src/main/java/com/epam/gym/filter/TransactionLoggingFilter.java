package com.epam.gym.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.regex.Pattern;

public class TransactionLoggingFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(TransactionLoggingFilter.class);
    public static final String TRANSACTION_ID_HEADER = "X-Transaction-Id";
    public static final String MDC_KEY = "transactionId";

    private static final Pattern SENSITIVE_JSON_PATTERN = Pattern.compile(
            "(\"(?:password|oldPassword|newPassword)\"\\s*:\\s*\")([^\"]*)(\")",
            Pattern.CASE_INSENSITIVE
    );

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String txId = request.getHeader(TRANSACTION_ID_HEADER);
        if (txId == null || txId.isBlank()) {
            txId = UUID.randomUUID().toString();
        }

        MDC.put(MDC_KEY, txId);
        response.setHeader(TRANSACTION_ID_HEADER, txId);

        ContentCachingRequestWrapper wrappedRequest = new ContentCachingRequestWrapper(request);
        ContentCachingResponseWrapper wrappedResponse = new ContentCachingResponseWrapper(response);

        try {
            log.info("[TX START] method={} uri={}", request.getMethod(), request.getRequestURI());
            filterChain.doFilter(wrappedRequest, wrappedResponse);
        } finally {
            String requestBody = maskSensitiveData(getContentAsString(wrappedRequest.getContentAsByteArray()));
            String responseBody = maskSensitiveData(getContentAsString(wrappedResponse.getContentAsByteArray()));

            log.info("[REST CALL] method={} uri={} status={} requestBody={} responseBody={}",
                    request.getMethod(),
                    request.getRequestURI(),
                    wrappedResponse.getStatus(),
                    requestBody.isBlank() ? "<empty>" : requestBody,
                    responseBody.isBlank() ? "<empty>" : responseBody
            );
            wrappedResponse.copyBodyToResponse();
            MDC.remove(MDC_KEY);
        }
    }

    private String getContentAsString(byte[] content) {
        if (content == null || content.length == 0) {
            return "";
        }
        return new String(content, StandardCharsets.UTF_8).replaceAll("\\s+", " ").trim();
    }

    static String maskSensitiveData(String payload) {
        if (payload == null || payload.isBlank()) {
            return "";
        }
        return SENSITIVE_JSON_PATTERN.matcher(payload).replaceAll("$1***$3");
    }
}
