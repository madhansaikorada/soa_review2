package com.klu.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI settlementServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Settlement Service API - Insurance Claim Management")
                        .description("CRUD APIs for claim settlements with Load-Balanced Claim validation & auto-status updates via Eureka.")
                        .version("1.0.0")
                        .contact(new Contact().name("Insurance Dev Team").email("support@insurance.com")));
    }
}
