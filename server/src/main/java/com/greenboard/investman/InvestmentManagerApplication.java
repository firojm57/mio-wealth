package com.greenboard.investman;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.context.event.ApplicationEnvironmentPreparedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@SpringBootApplication
@EnableJpaAuditing
@EntityScan(basePackages = "com.greenboard.investman.model")
public class InvestmentManagerApplication {

    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(InvestmentManagerApplication.class);
        // Boot's binder would pass an unresolved ${SPRING_DATASOURCE_PASSWORD} on as the password; fail fast and name it.
        app.addListeners((ApplicationListener<ApplicationEnvironmentPreparedEvent>) event ->
                event.getEnvironment().getRequiredProperty("spring.datasource.password"));
        app.run(args);
    }
}
