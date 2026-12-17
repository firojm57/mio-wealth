package com.greenboard.investman.config;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.cfg.DateTimeFeature;
import tools.jackson.databind.module.SimpleModule;

import java.time.LocalDateTime;

/** The API's JSON is pinned here, not left to library defaults: ISO date text, nulls written, unknown fields ignored. */
@Configuration
public class JacksonConfiguration {

    @Bean
    public JsonMapperBuilderCustomizer apiJsonCustomizer() {
        return builder -> builder
                .disable(DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS)
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .changeDefaultPropertyInclusion(incl -> incl.withValueInclusion(JsonInclude.Include.ALWAYS))
                .addModule(new SimpleModule("flexible-input")
                        .addDeserializer(LocalDateTime.class, new FlexibleLocalDateTimeDeserializer())
                        .addDeserializer(String.class, new TrimmingStringDeserializer()));
    }
}
