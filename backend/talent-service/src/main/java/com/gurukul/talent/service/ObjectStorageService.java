package com.gurukul.talent.service;

import com.gurukul.common.exception.ServiceUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.InputStream;

/**
 * Thin wrapper over {@link S3Client} for the bucket this service owns.
 * {@link S3Exception} is translated into {@link ServiceUnavailableException}
 * so a MinIO/S3 outage surfaces as a clean 503, matching how
 * {@code TalentServiceClientImpl} (hiring-service) wraps {@code RestClientException}.
 */
@Service
public class ObjectStorageService {

    private final S3Client s3Client;
    private final String bucket;

    public ObjectStorageService(S3Client s3Client, @Value("${gurukul.object-storage.bucket}") String bucket) {
        this.s3Client = s3Client;
        this.bucket = bucket;
    }

    public String upload(String key, InputStream content, long contentLength, String contentType) {
        try {
            PutObjectRequest request = PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .contentType(contentType)
                    .contentLength(contentLength)
                    .build();
            s3Client.putObject(request, RequestBody.fromInputStream(content, contentLength));
            return key;
        } catch (S3Exception e) {
            throw new ServiceUnavailableException("Object storage is unavailable while uploading " + key, e);
        }
    }

    /** Not called yet by anything in this service — built for a future download endpoint, mirroring hiring-service's pattern of building ahead of the first consumer. */
    public InputStream download(String key) {
        try {
            GetObjectRequest request = GetObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .build();
            return s3Client.getObject(request);
        } catch (S3Exception e) {
            throw new ServiceUnavailableException("Object storage is unavailable while downloading " + key, e);
        }
    }
}
