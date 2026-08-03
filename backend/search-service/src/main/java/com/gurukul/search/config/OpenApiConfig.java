package com.gurukul.search.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI gurukulOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Gurukul Search Service API")
                        .description("Elasticsearch-backed job search, kept in sync via a Kafka consumer reacting to "
                                + "hiring.requisition-published events — one of five services split out of the "
                                + "original Gurukul backend monolith (Prompt 10).")
                        .version("v1")
                        .contact(new Contact().name("Gurukul Engineering")));
    }
}
