package com.gurukul.talent.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

import java.net.URI;

/**
 * Builds an {@link S3Client} against MinIO locally and real AWS S3 in
 * production, purely through config — {@code forcePathStyle(true)} is
 * required for MinIO's virtual-hosted-style-incompatible bucket addressing,
 * and is harmless against real S3.
 */
@Configuration
public class ObjectStorageConfig {

    @Bean
    public S3Client s3Client(
            @Value("${gurukul.object-storage.endpoint}") String endpoint,
            @Value("${gurukul.object-storage.access-key}") String accessKey,
            @Value("${gurukul.object-storage.secret-key}") String secretKey,
            @Value("${gurukul.object-storage.region}") String region) {
        return S3Client.builder()
                .endpointOverride(URI.create(endpoint))
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey)))
                .forcePathStyle(true)
                .region(Region.of(region))
                .build();
    }
}
