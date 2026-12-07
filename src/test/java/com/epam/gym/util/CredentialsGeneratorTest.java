package com.epam.gym.util;

import org.junit.jupiter.api.Test;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class CredentialsGeneratorTest {

    private final CredentialsGenerator generator = new CredentialsGenerator();

    @Test
    void generateUsername_shouldHandleUniqueAndDuplicates() {
        assertEquals("Oleh.Liashyk", generator.generateUsername("  Oleh ", " Liashyk  ", u -> false));
        Set<String> existing = Set.of("Oleh.Liashyk", "Oleh.Liashyk1");
        assertEquals("Oleh.Liashyk2", generator.generateUsername("Oleh", "Liashyk", existing::contains));
    }

    @Test
    void generatePassword_shouldGenerateTenAlphanumericCharacters() {
        String password = generator.generatePassword();
        assertNotNull(password);
        assertEquals(10, password.length());
        assertTrue(password.matches("[A-Za-z0-9]{10}"));
    }

    @Test
    void generateUsername_shouldAppendSerialWhenDuplicateExists() {
        CredentialsGenerator generator = new CredentialsGenerator();
        String username = generator.generateUsername(
                "  Oleh  ", "  Liashyk  ",
                candidate -> candidate.equals("Oleh.Liashyk") || candidate.equals("Oleh.Liashyk1")
        );
        assertEquals("Oleh.Liashyk2", username);

        String password = generator.generatePassword();
        assertEquals(10, password.length());
        assertTrue(password.matches("[A-Za-z0-9]{10}"));
    }
}
