package com.lycheetech.movingapi.common.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.utils.StringUtils;

/**
 * Provides the {@link S3Presigner} used to generate short-lived, client-facing
 * presigned PUT URLs for direct-to-S3 uploads (see
 * {@code com.lycheetech.movingapi.media}).
 *
 * <p>Credentials are resolved through Spring's {@code Environment} (so values
 * loaded from a local {@code .env} file via spring-dotenv are visible here),
 * not the AWS SDK's default credential provider chain directly: that chain
 * reads real OS environment variables / JVM system properties, which
 * spring-dotenv does not populate. If {@code AWS_ACCESS_KEY_ID}/
 * {@code AWS_SECRET_ACCESS_KEY} are blank (e.g. in production, where real
 * credentials come from an instance/task role instead), we fall back to the
 * SDK's {@link DefaultCredentialsProvider} so no secrets are hardcoded here.
 */
@Configuration
public class S3Config {

    @Bean
    public S3Presigner s3Presigner(
            @Value("${aws.region}") String region,
            @Value("${AWS_ACCESS_KEY_ID:}") String accessKeyId,
            @Value("${AWS_SECRET_ACCESS_KEY:}") String secretAccessKey) {
        return S3Presigner.builder()
                .region(Region.of(region))
                .credentialsProvider(resolveCredentialsProvider(accessKeyId, secretAccessKey))
                .build();
    }

    private AwsCredentialsProvider resolveCredentialsProvider(String accessKeyId, String secretAccessKey) {
        if (StringUtils.isNotBlank(accessKeyId) && StringUtils.isNotBlank(secretAccessKey)) {
            return StaticCredentialsProvider.create(
                    AwsBasicCredentials.create(accessKeyId, secretAccessKey));
        }
        return DefaultCredentialsProvider.create();
    }
}
