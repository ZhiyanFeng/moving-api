package com.lycheetech.movingapi.notification;

import com.google.firebase.messaging.BatchResponse;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.MessagingErrorCode;
import com.google.firebase.messaging.MulticastMessage;
import com.google.firebase.messaging.Notification;
import com.google.firebase.messaging.SendResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * Thin wrapper around the Firebase Admin SDK for sending a push notification
 * to a batch of device tokens. Isolated from RfqNotificationListener so any
 * future event type (e.g. BID_CREATED) can reuse the same send/cleanup logic.
 * <p>
 * Fails soft: FCM errors are logged and swallowed rather than rethrown, so a
 * push-delivery problem never fails the surrounding SQS message processing
 * (missing a notification is acceptable; endlessly redelivering/DLQ-ing the
 * SQS message over it is not).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PushNotificationSender {

    // FCM's multicast API caps a single call at 500 tokens.
    private static final int FCM_MULTICAST_LIMIT = 500;

    private final FirebaseMessaging firebaseMessaging;
    private final DeviceTokenService deviceTokenService;

    public void sendToTokens(List<String> fcmTokens, String title, String body, Map<String, String> data) {
        if (fcmTokens.isEmpty()) {
            return;
        }

        for (int start = 0; start < fcmTokens.size(); start += FCM_MULTICAST_LIMIT) {
            List<String> batch = fcmTokens.subList(start, Math.min(start + FCM_MULTICAST_LIMIT, fcmTokens.size()));
            sendBatch(batch, title, body, data);
        }
    }

    private void sendBatch(List<String> batch, String title, String body, Map<String, String> data) {
        MulticastMessage message = MulticastMessage.builder()
                .addAllTokens(batch)
                .setNotification(Notification.builder().setTitle(title).setBody(body).build())
                .putAllData(data)
                .build();

        try {
            BatchResponse response = firebaseMessaging.sendEachForMulticast(message);
            log.info("Sent push notification to {}/{} devices", response.getSuccessCount(), batch.size());
            pruneDeadTokens(batch, response);
        } catch (FirebaseMessagingException ex) {
            log.warn("FCM multicast send failed for a batch of {} tokens: {}", batch.size(), ex.getMessage());
        }
    }

    // Deactivates any token FCM reports as permanently undeliverable, so
    // future dispatches stop wasting calls on it.
    private void pruneDeadTokens(List<String> batch, BatchResponse response) {
        List<SendResponse> responses = response.getResponses();
        for (int i = 0; i < responses.size(); i++) {
            SendResponse sendResponse = responses.get(i);
            if (sendResponse.isSuccessful()) {
                continue;
            }
            FirebaseMessagingException exception = sendResponse.getException();
            MessagingErrorCode errorCode = exception != null ? exception.getMessagingErrorCode() : null;
            String token = batch.get(i);
            if (errorCode == MessagingErrorCode.UNREGISTERED || errorCode == MessagingErrorCode.INVALID_ARGUMENT) {
                log.info("Deactivating dead FCM token (error: {})", errorCode);
                deviceTokenService.deactivateByToken(token);
            } else {
                log.warn("FCM delivery failed for a token (error: {})", errorCode);
            }
        }
    }
}
