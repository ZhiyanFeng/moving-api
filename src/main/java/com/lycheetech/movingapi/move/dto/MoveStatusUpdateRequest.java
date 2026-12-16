package com.lycheetech.movingapi.move.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * Lightweight progress update from the mover app (e.g. SCHEDULED ->
 * IN_PROGRESS -> COMPLETED). {@code status} is a booking_statuses.name.
 */
@Data
public class MoveStatusUpdateRequest {
    @NotBlank
    private String status;
}
