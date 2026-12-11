package com.epam.gym.controller;

import com.epam.gym.exception.AuthenticationException;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

public final class AuthHeaderParser {

    private AuthHeaderParser() {
    }

    public record AuthCredentials(String username, String password) {
    }

    public static AuthCredentials parse(String authorizationHeader) {
        if (authorizationHeader == null || authorizationHeader.isBlank()) {
            throw new AuthenticationException("Missing Authorization header");
        }
        if (authorizationHeader.startsWith("Basic ")) {
            String base64Part = authorizationHeader.substring("Basic ".length()).trim();
            try {
                String decoded = new String(Base64.getDecoder().decode(base64Part), StandardCharsets.UTF_8);
                int colonIndex = decoded.indexOf(':');
                if (colonIndex <= 0) {
                    throw new AuthenticationException("Invalid Basic authorization credentials");
                }
                return new AuthCredentials(
                        decoded.substring(0, colonIndex),
                        decoded.substring(colonIndex + 1)
                );
            } catch (IllegalArgumentException ex) {
                throw new AuthenticationException("Invalid Base64 in Authorization header");
            }
        }
        throw new AuthenticationException("Unsupported Authorization scheme");
    }
}
