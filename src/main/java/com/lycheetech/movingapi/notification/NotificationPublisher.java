package com.lycheetech.movingapi.notification;

import com.lycheetech.movingapi.notification.event.NotificationEvent;
import io.awspring.cloud.sqs.operations.SqsTemplate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Publishes recipient-targeted {@link NotificationEvent}s to SQS for
 * asynchronous push delivery by {@link DirectNotificationListener}.
 * <p>
 * Defers sending until the surrounding transaction commits so a rolled-back
 * change never triggers a notification, and fails soft so a publishing
 * problem never surfaces as an error to the caller.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationPublisher {

    private final SqsTemplate sqsTemplate;

    @Value("${app.sqs.direct-notification-queue}")
    private String queue;

    public void publish(NotificationEvent event) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    send(event);
                }
            });
        } else {
            send(event);
        }
    }

    private void send(NotificationEvent event) {
        try {
            sqsTemplate.send(queue, event);
        } catch (Exception ex) {
            log.warn("Failed to publish {} notification for {} {}: {}",
                    event.type(), event.recipientRole(), event.recipientId(), ex.getMessage());
        }
    }
}
