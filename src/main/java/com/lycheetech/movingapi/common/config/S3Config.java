package com.lycheetech.movingapi.common.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.utils.StringUtils;

import java.net.URI;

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
 *
 * <p>{@code aws.s3.endpoint} is blank by default (real AWS); the {@code local}
 * profile points it at LocalStack instead. Path-style access is forced
 * whenever a custom endpoint is set, since LocalStack doesn't support
 * virtual-hosted (bucket-subdomain) style addressing.
 */
@Configuration
public class S3Config {

    @Bean
    public S3Presigner s3Presigner(
            @Value("${aws.region}") String region,
            @Value("${aws.s3.endpoint:}") String endpoint,
            @Value("${AWS_ACCESS_KEY_ID:}") String accessKeyId,
            @Value("${AWS_SECRET_ACCESS_KEY:}") String secretAccessKey) {
        S3Presigner.Builder builder = S3Presigner.builder()
                .region(Region.of(region))
                .credentialsProvider(resolveCredentialsProvider(accessKeyId, secretAccessKey));

        if (StringUtils.isNotBlank(endpoint)) {
            builder.endpointOverride(URI.create(endpoint))
                    .serviceConfiguration(S3Configuration.builder()
                            .pathStyleAccessEnabled(true)
                            .build());
        }

        return builder.build();
    }

    private AwsCredentialsProvider resolveCredentialsProvider(String accessKeyId, String secretAccessKey) {
        if (StringUtils.isNotBlank(accessKeyId) && StringUtils.isNotBlank(secretAccessKey)) {
            return StaticCredentialsProvider.create(
                    AwsBasicCredentials.create(accessKeyId, secretAccessKey));
        }
        return DefaultCredentialsProvider.create();
    }
}
