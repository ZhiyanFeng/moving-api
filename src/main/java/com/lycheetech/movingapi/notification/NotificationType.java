package com.lycheetech.movingapi.notification;

/**
 * Kind of a recipient-targeted {@link com.lycheetech.movingapi.notification.event.NotificationEvent}
 * published via {@link NotificationPublisher}. Sent to the client in the push
 * payload's {@code type} data field so the app can route the tap.
 */
public enum NotificationType {
    BID_RECEIVED,
    BID_ACCEPTED,
    BID_REJECTED
}
