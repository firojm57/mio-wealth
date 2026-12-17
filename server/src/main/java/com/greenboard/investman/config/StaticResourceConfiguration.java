package com.greenboard.investman.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.time.Duration;

/**
 * The UI build puts a content hash in every JavaScript, CSS and font file name, so those files never change and are
 * cached for a year. {@code index.html} is not matched here and keeps Spring Security's no-store, so each visit reads
 * the newest file names. Only hashed files may go under {@code /media/}.
 */
@Configuration
public class StaticResourceConfiguration implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        CacheControl forAYear = CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable();
        registry.addResourceHandler("/*.js", "/*.css").addResourceLocations("classpath:/static/").setCacheControl(forAYear);
        registry.addResourceHandler("/media/**").addResourceLocations("classpath:/static/media/").setCacheControl(forAYear);
    }
}
