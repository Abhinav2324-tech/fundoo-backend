/*
 * Checks that the Fundoo backend starts with its expected application
 * configuration.
 */
package com.bridgelabz.fundoonotes;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Clock;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.security.crypto.password.PasswordEncoder;

@SpringBootTest
class FundooNotesApplicationTests {

    @Autowired
    ApplicationContext context;

    @Test
    void loadsTheApplicationContext() throws Exception {
        // Check that the code loads the application context.
        assertNotNull(context.getBean(FundooNotesApplication.class));
    }

    @Test
    void configuresUtcAsTheApplicationTimeZone() throws Exception {
        // Exercise configures utc as the application time zone and check the expected outcome.
        assertEquals(java.time.ZoneOffset.UTC, context.getBean(Clock.class).getZone());
    }

    @Test
    void usesAnIsolatedTestDatabase() throws Exception {
        // Check that the code uses an isolated test database.
        try (var connection = context.getBean(DataSource.class).getConnection()) {
            assertTrue(connection.getMetaData().getURL().startsWith("jdbc:h2:mem:"));
        }
    }

    @Test
    void encodesPasswordsAndMatchesTheOriginal() throws Exception {
        // Exercise encodes passwords and matches the original and check the expected outcome.
        var encoder = context.getBean(PasswordEncoder.class);
        String digest = encoder.encode("example-test-passphrase");
        assertNotEquals("example-test-passphrase", digest);
        assertTrue(encoder.matches("example-test-passphrase", digest));
    }

    @Test
    void doesNotMatchDifferentPasswords() throws Exception {
        // Exercise does not match different passwords and check the expected outcome.
        var encoder = context.getBean(PasswordEncoder.class);
        assertFalse(encoder.matches("different-password", encoder.encode("example-test-passphrase")));
    }
}
