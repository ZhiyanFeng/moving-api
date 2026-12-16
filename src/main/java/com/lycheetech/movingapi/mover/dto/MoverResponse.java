package com.lycheetech.movingapi.mover.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

@Data
@Builder
public class MoverResponse {
    private UUID id;
    private String name;
    private String companyName;
    private String email;
    private String phoneNumber;
    private String address;
    private String description;
    private String avatarUrl;
    private String vehicleUrl;
    private Set<String> serviceAreas;
    private Set<String> services;
    // IDs matching serviceAreas/services, so clients can prefill selections.
    private Set<Long> serviceAreaIds;
    private Set<Long> serviceIds;
    // Mover-wide flag, denormalized onto every mover_service_areas row.
    private boolean acceptsLongDistance;
    // True once the mover has at least one service area and one moving
    // service; false means onboarding was left incomplete via "Save & Finish Later".
    private boolean profileCompleted;
    private LocalDateTime createdAt;
    // Denormalized rating cache; null = no reviews yet.
    private BigDecimal averageRating;
    private Integer reviewCount;
}

