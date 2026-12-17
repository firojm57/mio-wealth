package com.greenboard.investman.config;

import com.greenboard.investman.security.JwtAuthenticationFilter;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.security.SecurityScheme.In;
import io.swagger.v3.oas.models.security.SecurityScheme.Type;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfiguration {

    @Bean
    public OpenAPI customOpenAPI() {
        final String securitySchemeName = "SessionCookie";
        return new OpenAPI()
                .info(new Info()
                        .title("Mio Wealth REST API")
                        .version("v1.0")
                        .description("Cloud-native financial management, asset tracking, and investment API.")
                        .contact(new Contact().name("Mio Wealth Engineering"))
                        .license(new License().name("Proprietary")))
                .addSecurityItem(new SecurityRequirement().addList(securitySchemeName))
                .components(new Components()
                        .addSecuritySchemes(securitySchemeName,
                                new SecurityScheme()
                                        .description("Set by POST /api/v1/auth/login; the browser sends it on its own.")
                                        .type(Type.APIKEY)
                                        .in(In.COOKIE)
                                        .name(JwtAuthenticationFilter.SESSION_COOKIE)));
    }
}
