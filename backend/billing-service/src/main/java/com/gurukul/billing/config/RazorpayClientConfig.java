package com.gurukul.billing.config;

import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * A single shared {@link RazorpayClient}, built once at startup from
 * {@link RazorpayProperties}. The constructor itself only builds an HTTP
 * client and stashes the key/secret for Basic Auth on every call — it does
 * not make a network call, so this bean initializes fine even against the
 * placeholder credentials in application.yml (the failure, if any, would
 * only surface the first time a real API call is attempted).
 */
@Configuration
@RequiredArgsConstructor
public class RazorpayClientConfig {

    private final RazorpayProperties razorpayProperties;

    @Bean
    public RazorpayClient razorpayClient() throws RazorpayException {
        return new RazorpayClient(razorpayProperties.getKeyId(), razorpayProperties.getKeySecret());
    }
}
