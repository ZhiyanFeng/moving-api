package com.lycheetech.movingapi.notification;

/**
 * Identifies which table {@code UserDevice.recipientId} refers to (there is
 * no FK, so this discriminator is the only thing tying a device token back
 * to a user or mover row).
 */
public enum RecipientRole {
    USER,
    MOVER
}
