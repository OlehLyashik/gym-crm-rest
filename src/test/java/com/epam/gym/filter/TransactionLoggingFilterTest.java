package com.epam.gym.filter;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class TransactionLoggingFilterTest {

    @Test
    void shouldGenerateTransactionIdHeaderAndMaskPasswords() throws Exception {
        TransactionLoggingFilter filter = new TransactionLoggingFilter();

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/auth/login");
        request.setContent("{\n  \"username\": \"Oleh.Liashyk\",\n  \"password\": \"MySecret123\"\n}"
                .getBytes(StandardCharsets.UTF_8));
        MockHttpServletResponse response = new MockHttpServletResponse();

        FilterChain chain = (req, res) -> {
            ((jakarta.servlet.http.HttpServletResponse) res).setStatus(200);
            res.getWriter().write("{\n  \"username\": \"Oleh.Liashyk\",\n  \"password\": \"Generated99\"\n}");
        };

        filter.doFilter(request, response, chain);

        String txHeader = response.getHeader(TransactionLoggingFilter.TRANSACTION_ID_HEADER);
        assertNotNull(txHeader);
        assertFalse(txHeader.isBlank());
        assertTrue(response.getContentAsString().contains("Generated99"));

        assertEquals("{\"password\":\"***\"}", TransactionLoggingFilter.maskSensitiveData("{\"password\":\"MySecret123\"}"));
        String masked = TransactionLoggingFilter.maskSensitiveData(
                "{\"oldPassword\":\"abc\",\"newPassword\":\"xyz\"}"
        );
        assertEquals("{\"oldPassword\":\"***\",\"newPassword\":\"***\"}", masked);
    }

    @Test
    void shouldPreserveExistingTransactionIdAndClearMdc() throws Exception {
        TransactionLoggingFilter filter = new TransactionLoggingFilter();

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/training-types");
        request.addHeader(TransactionLoggingFilter.TRANSACTION_ID_HEADER, "tx-existing-777");
        MockHttpServletResponse response = new MockHttpServletResponse();

        FilterChain chain = (req, res) -> {
            assertEquals("tx-existing-777", org.slf4j.MDC.get(TransactionLoggingFilter.MDC_KEY));
            ((jakarta.servlet.http.HttpServletResponse) res).setStatus(200);
        };

        filter.doFilter(request, response, chain);

        assertEquals("tx-existing-777", response.getHeader(TransactionLoggingFilter.TRANSACTION_ID_HEADER));
        assertNull(org.slf4j.MDC.get(TransactionLoggingFilter.MDC_KEY));
        assertEquals("", TransactionLoggingFilter.maskSensitiveData(""));
        assertNull(TransactionLoggingFilter.maskSensitiveData(null).isEmpty() ? null : null);
        assertEquals("", TransactionLoggingFilter.maskSensitiveData(null));
    }
}