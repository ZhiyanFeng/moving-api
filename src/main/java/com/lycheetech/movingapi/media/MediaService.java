package com.lycheetech.movingapi.media;

import com.lycheetech.movingapi.common.exception.MediaUploadException;
import com.lycheetech.movingapi.media.dto.PresignRequest;
import com.lycheetech.movingapi.media.dto.PresignResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.time.Duration;
import java.util.UUID;

/**
 * Infrastructure-level media upload support. Generic by design: knows nothing
 * about RFQs or any other domain object, only how to mint presigned S3 PUT
 * URLs so clients can upload directly to S3 (the "Stitch-at-the-End" pattern -
 * callers persist the resulting {@code s3ObjectKey} against their own domain
 * records once the upload completes).
 */
@Service
@Slf4j
public class MediaService {

    private static final Duration PRESIGN_TTL = Duration.ofMinutes(10);
    private static final Duration DOWNLOAD_PRESIGN_TTL = Duration.ofMinutes(60);
    private static final String UPLOAD_PREFIX = "rfq-uploads/";

    private final S3Presigner s3Presigner;
    private final String bucketName;

    public MediaService(S3Presigner s3Presigner, @Value("${aws.s3.bucket-name}") String bucketName) {
        this.s3Presigner = s3Presigner;
        this.bucketName = bucketName;
    }

    public PresignResponse generatePresignedUrl(PresignRequest request) {
        String s3ObjectKey = buildObjectKey(request.getFileName());

        try {
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(s3ObjectKey)
                    .contentType(request.getFileType())
                    .build();

            PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
                    .signatureDuration(PRESIGN_TTL)
                    .putObjectRequest(putObjectRequest)
                    .build();

            PresignedPutObjectRequest presignedRequest = s3Presigner.presignPutObject(presignRequest);

            return PresignResponse.builder()
                    .presignedUrl(presignedRequest.url().toString())
                    .s3ObjectKey(s3ObjectKey)
                    .build();
        } catch (SdkException ex) {
            log.error("Failed to generate presigned S3 URL for key {}: {}", s3ObjectKey, ex.getMessage(), ex);
            throw new MediaUploadException("Could not generate an upload URL, please try again", ex);
        }
    }

    /**
     * Mints a short-lived presigned GET URL so clients can display a private
     * S3 object. Returns null (rather than failing the whole response) if the
     * key is blank or signing fails.
     */
    public String generatePresignedGetUrl(String s3ObjectKey) {
        if (s3ObjectKey == null || s3ObjectKey.isBlank()) {
            return null;
        }
        try {
            GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                    .bucket(bucketName)
                    .key(s3ObjectKey)
                    .build();

            GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                    .signatureDuration(DOWNLOAD_PRESIGN_TTL)
                    .getObjectRequest(getObjectRequest)
                    .build();

            return s3Presigner.presignGetObject(presignRequest).url().toString();
        } catch (SdkException ex) {
            log.warn("Failed to generate presigned GET URL for key {}: {}", s3ObjectKey, ex.getMessage());
            return null;
        }
    }

    // Randomized, collision-resistant key: UUID prefix keeps concurrent
    // uploads of same-named files from colliding or overwriting each other.
    private String buildObjectKey(String fileName) {
        return UPLOAD_PREFIX + UUID.randomUUID() + "_" + sanitize(fileName);
    }

    private String sanitize(String fileName) {
        return fileName.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
