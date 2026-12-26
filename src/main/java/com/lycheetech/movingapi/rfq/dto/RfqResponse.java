package com.lycheetech.movingapi.rfq.dto;

import lombok.Builder;
import lombok.Data;

import com.lycheetech.movingapi.rfq.TimeWindow;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
public class RfqResponse {
    private UUID id;
    private UUID userId;
    private String userName;
    private Long serviceId;
    private String serviceName;
    private String status;
    private RfqAddress originAddress;
    private RfqAddress destinationAddress;
    // Resolved from originAddress.city at create/update time; null if the
    // city has no known metro area alias (see GeographyResolutionService).
    private Long originMetroAreaId;
    private String originMetroAreaName;
    private LocalDate moveDate;
    private TimeWindow timeWindow;
    private Integer roomsToMove;
    // Backend-calculated truck/crew sizing estimate - see
    // RfqService.calculateEstimatedCubicFeet; never client-supplied.
    private Integer estimatedCubicFeet;
    private boolean isFlexibleDate;
    private String notes;
    private List<SpecialtyItem> specialtyItems;
    private List<RfqAdditionalServiceResponse> additionalServices;
    // Estimated driving distance (km) between origin and destination, via
    // Google Distance Matrix API; null if unavailable.
    private BigDecimal estimatedDistanceKm;
    private List<RfqPhotoResponse> photos;
    private LocalDateTime createdAt;
}

