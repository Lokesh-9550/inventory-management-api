package com.example.inventory.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI inventoryOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Inventory Management REST API")
                        .description("Full-stack inventory management system: products, categories, suppliers, "
                                + "stock in/out/adjustment transactions, low-stock alerts and a web dashboard.")
                        .version("1.0.0")
                        .contact(new Contact().name("Inventory Management API")))
                .addServersItem(new Server().url("/").description("Default server URL"));
    }
}