package com.lycheetech.movingapi.notification;

import com.lycheetech.movingapi.auth.firebase.FirebaseUserPrincipal;
import com.lycheetech.movingapi.mover.Mover;
import com.lycheetech.movingapi.mover.MoverRepository;
import com.lycheetech.movingapi.notification.dto.RegisterDeviceRequest;
import com.lycheetech.movingapi.user.User;
import com.lycheetech.movingapi.user.UserRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Registers/deregisters FCM device tokens for the authenticated caller,
 * whether they're a User or a Mover. Kept isolated in the notification
 * package so it (and user_devices) can be split out into its own
 * microservice later without entangling user/mover domain code.
 */
@RestController
@RequestMapping("/api/notifications/devices")
@RequiredArgsConstructor
public class DeviceTokenController {

    private final DeviceTokenService deviceTokenService;
    private final UserRepository userRepository;
    private final MoverRepository moverRepository;

    @PostMapping
    public ResponseEntity<Void> register(@AuthenticationPrincipal FirebaseUserPrincipal principal,
                                          @Valid @RequestBody RegisterDeviceRequest request) {
        Recipient recipient = resolveRecipient(principal.getUid());
        deviceTokenService.upsertDeviceToken(recipient.id(), recipient.role(), request.getFcmToken(), request.getPlatform());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping
    public ResponseEntity<Void> deregister(@AuthenticationPrincipal FirebaseUserPrincipal principal,
                                            @RequestParam String fcmToken) {
        Recipient recipient = resolveRecipient(principal.getUid());
        deviceTokenService.deactivateDeviceToken(recipient.id(), recipient.role(), fcmToken);
        return ResponseEntity.noContent().build();
    }

    /**
     * Resolves the authenticated Firebase UID to whichever account it
     * belongs to. A given firebase_uid should only ever match a User or a
     * Mover, never both.
     */
    private Recipient resolveRecipient(String firebaseUid) {
        return userRepository.findByFirebaseUid(firebaseUid)
                .map(User::getId)
                .map(id -> new Recipient(id, RecipientRole.USER))
                .or(() -> moverRepository.findByFirebaseUid(firebaseUid)
                        .map(Mover::getId)
                        .map(id -> new Recipient(id, RecipientRole.MOVER)))
                .orElseThrow(() -> new AccessDeniedException("No user or mover account found for this caller"));
    }

    private record Recipient(UUID id, RecipientRole role) {
    }
}
