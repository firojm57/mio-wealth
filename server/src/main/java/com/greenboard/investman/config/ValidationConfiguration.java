package com.greenboard.investman.config;

import org.springframework.boot.autoconfigure.validation.ValidationConfigurationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/** Mio Wealth serves India, so "today" in date checks such as {@code @PastOrPresent} is India's today, whatever the server's zone. */
@Configuration
public class ValidationConfiguration {

    @Bean
    public ValidationConfigurationCustomizer indiaClock() {
        Clock india = Clock.system(ZoneId.of("Asia/Kolkata"));
        return config -> config.clockProvider(() -> india);
    }
}
