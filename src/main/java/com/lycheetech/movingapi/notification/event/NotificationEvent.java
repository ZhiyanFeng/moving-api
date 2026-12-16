package com.lycheetech.movingapi.notification.event;

import com.lycheetech.movingapi.notification.NotificationType;
import com.lycheetech.movingapi.notification.RecipientRole;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Recipient-targeted push notification published to the
 * {@code app.sqs.direct-notification-queue} SQS queue and consumed by
 * {@code DirectNotificationListener}. Unlike {@link RfqNotificationEvent}
 * (which is fanned out to every mover in a metro area), this targets a single
 * user or mover and carries the fully rendered title/body.
 */
public record NotificationEvent(
        NotificationType type,
        UUID recipientId,
        RecipientRole recipientRole,
        String title,
        String body,
        Map<String, String> data,
        Instant occurredAt) {

    public static NotificationEvent of(NotificationType type, UUID recipientId, RecipientRole recipientRole,
                                       String title, String body, Map<String, String> data) {
        return new NotificationEvent(type, recipientId, recipientRole, title, body,
                data != null ? Map.copyOf(data) : Map.of(), Instant.now());
    }
}
