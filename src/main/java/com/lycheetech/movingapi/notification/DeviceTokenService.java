package com.lycheetech.movingapi.notification;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DeviceTokenService {

    private final UserDeviceRepository userDeviceRepository;

    /**
     * Registers (or re-registers) a device's FCM token for the given recipient.
     * Lookups are keyed by the token itself first, since the same physical
     * device/token can be handed off between accounts (e.g. a different user
     * or mover logging in on a shared device) - in that case we simply
     * reassign ownership of the existing row rather than creating a duplicate.
     */
    @Transactional
    public void upsertDeviceToken(UUID recipientId, RecipientRole role, String fcmToken, DevicePlatform platform) {
        UserDevice device = userDeviceRepository.findByFcmToken(fcmToken)
                .orElseGet(() -> UserDevice.builder()
                        .fcmToken(fcmToken)
                        .build());

        device.setRecipientId(recipientId);
        device.setRecipientRole(role);
        device.setPlatform(platform);
        device.setActive(true);
        device.setUpdatedAt(OffsetDateTime.now());

        userDeviceRepository.save(device);
    }

    /**
     * Marks a device token inactive (e.g. on logout) so it's excluded from
     * future push dispatch lookups. The recipientId/role are accepted to
     * scope the deactivation to the caller's own token, but are not otherwise
     * required to locate the row since fcmToken is unique.
     */
    @Transactional
    public void deactivateDeviceToken(UUID recipientId, RecipientRole role, String fcmToken) {
        userDeviceRepository.findByFcmToken(fcmToken)
                .filter(device -> device.getRecipientId().equals(recipientId) && device.getRecipientRole() == role)
                .ifPresent(device -> {
                    device.setActive(false);
                    device.setUpdatedAt(OffsetDateTime.now());
                    userDeviceRepository.save(device);
                });
    }

    /**
     * Marks a device token inactive without regard to recipient/role,
     * because this is called from PushNotificationSender when FCM itself
     * reports a token as unregistered/invalid - at that point the token is
     * simply dead and should stop being targeted, regardless of who it's
     * currently assigned to.
     */
    @Transactional
    public void deactivateByToken(String fcmToken) {
        userDeviceRepository.findByFcmToken(fcmToken)
                .ifPresent(device -> {
                    device.setActive(false);
                    device.setUpdatedAt(OffsetDateTime.now());
                    userDeviceRepository.save(device);
                });
    }
}
