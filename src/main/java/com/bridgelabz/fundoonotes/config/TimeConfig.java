/*
 * Supplies the application clock so time-dependent operations share a
 * consistent time source.
 */
package com.bridgelabz.fundoonotes.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TimeConfig {
    // This signature is part of the contract implemented by the application layer.
    @Bean
    Clock applicationClock() {
        return Clock.systemUTC();
    }
}
