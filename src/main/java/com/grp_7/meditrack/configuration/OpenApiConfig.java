package com.grp_7.meditrack.configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Exposes a JWT Bearer scheme in Swagger UI so the "Authorize" button appears.
 * Use POST /api/auth/login first, then paste only the token (Swagger adds "Bearer ").
 */
@Configuration
public class OpenApiConfig {

    public static final String SECURITY_SCHEME_NAME = "bearer-jwt";

    @Bean
    public OpenAPI meditrackOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("MediTrack API")
                        .version("v0")
                        .description("Protected routes need a JWT. Call POST /api/auth/login, copy `data.authToken`, then Authorize."))
                .components(new Components()
                        .addSecuritySchemes(SECURITY_SCHEME_NAME,
                                new SecurityScheme()
                                        .name(SECURITY_SCHEME_NAME)
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description("JWT from login response: `data.authToken`")));
    }
}
