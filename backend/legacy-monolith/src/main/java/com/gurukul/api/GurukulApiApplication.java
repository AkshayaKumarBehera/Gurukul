package com.gurukul.api;

import com.gurukul.api.security.jwt.JwtProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(JwtProperties.class)
public class GurukulApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(GurukulApiApplication.class, args);
    }
}
