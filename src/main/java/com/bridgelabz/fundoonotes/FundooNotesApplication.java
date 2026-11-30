/*
 * Starts the Spring Boot backend for Fundoo Notes and loads its configured
 * services.
 */
package com.bridgelabz.fundoonotes;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class FundooNotesApplication {

    public static void main(String[] args) {
        // Pass startup arguments to Spring Boot to create the application context.
        SpringApplication.run(FundooNotesApplication.class, args);
    }
}
