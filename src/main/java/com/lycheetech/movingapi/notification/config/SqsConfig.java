package com.lycheetech.movingapi.notification.config;

import io.awspring.cloud.sqs.support.converter.MessagingMessageConverter;
import io.awspring.cloud.sqs.support.converter.SqsMessagingMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.services.sqs.model.Message;
import tools.jackson.databind.json.JsonMapper;

/**
 * Wires SQS message (de)serialization for the notification module so that
 * {@code record} DTOs containing {@link java.util.UUID}, {@link java.time.Instant}
 * and {@code Map<String, String>} fields convert cleanly to/from the JSON
 * payloads used by both {@code SqsTemplate} and {@code @SqsListener}.
 * <p>
 * Spring Boot 4 / Jackson 3's {@link JsonMapper} already bundles java.time
 * (JSR-310) support directly in {@code jackson-databind} (no separate
 * {@code jackson-datatype-jsr310}-style module is needed, unlike classic
 * Jackson 2), and {@code UUID}/{@code Map} are core supported types. This
 * bean simply reuses the same Boot-managed {@link JsonMapper} that the rest
 * of the application already uses for HTTP JSON, so SQS payloads stay
 * consistent with it; Spring Cloud AWS's auto-configuration would otherwise
 * wire an equivalent converter implicitly, but declaring it explicitly here
 * keeps the notification module's serialization self-contained and
 * documented for future extraction into its own microservice.
 */
@Configuration
public class SqsConfig {

    @Bean
    public MessagingMessageConverter<Message> sqsMessagingMessageConverter(JsonMapper jsonMapper) {
        return new SqsMessagingMessageConverter(jsonMapper);
    }
}
