package com.lycheetech.movingapi.notification.event;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Published to the {@code app.sqs.notification-queue} SQS queue when an RFQ
 * is created, and consumed by {@code RfqNotificationListener} to fan out a
 * push notification to movers servicing the RFQ's origin metro area.
 * <p>
 * Carries the display fields the listener needs ({@code metroAreaName},
 * {@code moveDate}) directly, rather than re-querying {@code rfqs} from the
 * notification module, so this module stays decoupled from the rfq schema
 * and can be extracted into its own microservice later.
 *
 * @param originMetroAreaId resolved metro area id of the RFQ's origin
 *                          address (see GeographyResolutionService); null if
 *                          resolution failed, in which case the listener
 *                          skips mover fan-out entirely.
 */
public record RfqNotificationEvent(
        NotificationEventType type,
        UUID rfqId,
        Long originMetroAreaId,
        String metroAreaName,
        LocalDate moveDate,
        Instant occurredAt) {
}
