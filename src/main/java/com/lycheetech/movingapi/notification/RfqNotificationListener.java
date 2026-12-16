package com.lycheetech.movingapi.notification;

import com.lycheetech.movingapi.mover.MoverServiceAreaRepository;
import com.lycheetech.movingapi.notification.event.RfqNotificationEvent;
import io.awspring.cloud.sqs.annotation.SqsListener;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Consumes {@link RfqNotificationEvent}s from the SQS notification queue and
 * fans out a push notification to every mover whose service areas roll up
 * to the RFQ's resolved origin metro area (mover_service_areas -> sub_areas
 * -> metro_areas).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class RfqNotificationListener {

    private final MoverServiceAreaRepository moverServiceAreaRepository;
    private final UserDeviceRepository userDeviceRepository;
    private final PushNotificationSender pushNotificationSender;

    @SqsListener("${app.sqs.notification-queue}")
    public void onNotificationEvent(RfqNotificationEvent event) {
        switch (event.type()) {
            case RFQ_CREATED -> handleRfqCreated(event);
            default -> log.debug("No handler for notification event type {}; ignoring", event.type());
        }
    }

    private void handleRfqCreated(RfqNotificationEvent event) {
        if (event.originMetroAreaId() == null) {
            log.debug("RFQ {} has no resolved metro area; skipping mover fan-out", event.rfqId());
            return;
        }

        List<UUID> moverIds = moverServiceAreaRepository.findMoverIdsByMetroAreaId(event.originMetroAreaId());
        if (moverIds.isEmpty()) {
            log.debug("No movers service metro area {}; nothing to notify for RFQ {}",
                    event.originMetroAreaId(), event.rfqId());
            return;
        }

        List<String> tokens = moverIds.stream()
                .flatMap(moverId -> userDeviceRepository
                        .findByRecipientIdAndRecipientRoleAndIsActiveTrue(moverId, RecipientRole.MOVER)
                        .stream())
                .map(UserDevice::getFcmToken)
                .toList();

        if (tokens.isEmpty()) {
            log.debug("No active device tokens for movers servicing metro area {}; RFQ {}",
                    event.originMetroAreaId(), event.rfqId());
            return;
        }

        pushNotificationSender.sendToTokens(
                tokens,
                "New move request near you",
                buildBody(event),
                Map.of("type", event.type().name(), "rfqId", event.rfqId().toString()));
    }

    private String buildBody(RfqNotificationEvent event) {
        String where = event.metroAreaName() != null ? event.metroAreaName() : "your area";
        String when = event.moveDate() != null ? " on " + event.moveDate() : "";
        return "A new move request was posted in " + where + when + ". Tap to view and place a bid.";
    }
}
