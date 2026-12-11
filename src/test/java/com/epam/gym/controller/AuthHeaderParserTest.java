package com.epam.gym.controller;

import com.epam.gym.exception.AuthenticationException;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class AuthHeaderParserTest {

    private String basicAuth(String raw) {
        return "Basic " + Base64.getEncoder().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void shouldParseValidBasicCredentialsIncludingPasswordWithColon() {
        AuthHeaderParser.AuthCredentials creds = AuthHeaderParser.parse(basicAuth("Oleh.Liashyk:p@ss:123"));

        assertEquals("Oleh.Liashyk", creds.username());
        assertEquals("p@ss:123", creds.password());
    }

    @Test
    void shouldThrowWhenHeaderIsNullOrBlank() {
        assertThrows(AuthenticationException.class, () -> AuthHeaderParser.parse(null));
        assertThrows(AuthenticationException.class, () -> AuthHeaderParser.parse("   "));
    }

    @Test
    void shouldThrowWhenSchemeIsNotBasic() {
        assertThrows(AuthenticationException.class, () -> AuthHeaderParser.parse("Bearer some-token"));
        assertThrows(AuthenticationException.class, () -> AuthHeaderParser.parse("BasicNoSpace"));
    }

    @Test
    void shouldThrowWhenBase64IsInvalid() {
        assertThrows(AuthenticationException.class, () -> AuthHeaderParser.parse("Basic !!!not-base64!!!"));
    }

    @Test
    void shouldThrowWhenDecodedCredentialsHaveNoColonOrEmptyUsername() {
        assertThrows(AuthenticationException.class, () -> AuthHeaderParser.parse(basicAuth("NoColonHere")));
        assertThrows(AuthenticationException.class, () -> AuthHeaderParser.parse(basicAuth(":onlyPassword")));
    }
}