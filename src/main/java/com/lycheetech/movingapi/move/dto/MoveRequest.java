package com.lycheetech.movingapi.move.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
public class MoveRequest {

    @NotNull
    private UUID rfqId;

    @NotNull
    private UUID moverId;

    @NotNull
    private UUID customerId;

    @NotNull
    private UUID bidId;


    @NotNull
    private Long statusId;

    // Pickup/dropoff addresses are no longer supplied by the client: they
    // are auto-derived from the RFQ's originAddress/destinationAddress
    // snapshot and persisted into the addresses table when the move is
    // created (see MoveService.create / AddressService.saveFromRfq).

    // Historical Snapshots (Locked in at time of billing)
    @NotNull
    private String finalPickupAddressText;

    @NotNull
    private String finalDropoffAddressText;

    private Integer billedDistanceMeters;
    private BigDecimal finalPrice;

    @NotNull
    private LocalDateTime scheduledDate;

    private String notes;
}

