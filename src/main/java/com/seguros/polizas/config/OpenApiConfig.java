package com.seguros.polizas.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Pólizas API — Seguros Bolívar")
                        .description("API REST para la gestión de pólizas de seguros de arrendamiento de inmuebles. " +
                                "Soporta pólizas de tipo Individual y Colectiva con operaciones de consulta, renovación y cancelación.")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Juan García")
                                .email("juangarcia123457854@gmail.com")))
                .components(new Components()
                        .addSecuritySchemes("ApiKey", new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER)
                                .name("x-api-key")
                                .description("API Key requerida para todos los endpoints. Valor: 123456")));
    }
}
