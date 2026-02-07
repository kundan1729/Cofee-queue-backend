package com.coffeeshop.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI coffeeShopOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Smart Coffee Shop Queue System API")
                        .description("Priority-based queue management system for a coffee shop with 3 baristas")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Coffee Shop Dev Team")
                                .email("dev@coffeeshop.com")));
    }
}
