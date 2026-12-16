package com.lycheetech.movingapi.notification.event;

/**
 * Discriminates the kind of domain event published to the SQS notification
 * queue (see {@code RfqNotificationEvent}). Only {@link #RFQ_CREATED} has a
 * handler today ({@code RfqNotificationListener}); the others are reserved
 * so the same queue/event envelope can be reused as more push notifications
 * are added.
 */
public enum NotificationEventType {
    RFQ_CREATED,
    BID_CREATED
}
