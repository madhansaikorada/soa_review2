package com.example.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customerServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Customer Service API - Insurance Claim Management")
                        .description("CRUD APIs for customer management: Create, Read, Update, Delete customers.")
                        .version("1.0.0")
                        .contact(new Contact().name("Insurance Dev Team").email("support@insurance.com")));
    }
}
