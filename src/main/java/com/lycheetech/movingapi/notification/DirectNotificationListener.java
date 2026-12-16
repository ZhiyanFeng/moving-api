package com.lycheetech.movingapi.notification;

import com.lycheetech.movingapi.notification.event.NotificationEvent;
import io.awspring.cloud.sqs.annotation.SqsListener;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Consumes recipient-targeted {@link NotificationEvent}s (published by
 * {@link NotificationPublisher}) and pushes them to every active device of
 * that single user or mover.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DirectNotificationListener {

    private final UserDeviceRepository userDeviceRepository;
    private final PushNotificationSender pushNotificationSender;

    @SqsListener("${app.sqs.direct-notification-queue}")
    public void onNotificationEvent(NotificationEvent event) {
        List<String> tokens = userDeviceRepository
                .findByRecipientIdAndRecipientRoleAndIsActiveTrue(event.recipientId(), event.recipientRole())
                .stream()
                .map(UserDevice::getFcmToken)
                .toList();

        if (tokens.isEmpty()) {
            log.debug("No active device tokens for {} {}; dropping {} notification",
                    event.recipientRole(), event.recipientId(), event.type());
            return;
        }

        Map<String, String> data = new HashMap<>(event.data() != null ? event.data() : Map.of());
        data.put("type", event.type().name());
        pushNotificationSender.sendToTokens(tokens, event.title(), event.body(), data);
    }
}
