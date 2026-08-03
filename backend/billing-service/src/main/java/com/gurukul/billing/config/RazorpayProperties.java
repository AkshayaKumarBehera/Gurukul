package com.gurukul.billing.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/** Binds the {@code gurukul.razorpay.*} keys from application.yml — see that file's comment for the TEST-mode-keys caveat. */
@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "gurukul.razorpay")
public class RazorpayProperties {

    private String keyId;
    private String keySecret;
    private String webhookSecret;
}
