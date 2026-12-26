package com.lycheetech.movingapi.rfq.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

import com.lycheetech.movingapi.rfq.TimeWindow;

import java.time.LocalDate;
import java.util.List;

@Data
public class RfqRequest {

    @NotNull
    private Long serviceId;

    private Long statusId;

    @NotNull
    @Valid
    private RfqAddress originAddress;

    @NotNull
    @Valid
    private RfqAddress destinationAddress;

    @NotNull
    @Future
    private LocalDate moveDate;

    // Customer-selected preferred time of day for the move.
    @NotNull
    private TimeWindow timeWindow;

    // Customer-selected move size (0 = Studio / Few Specific Items /
    // Storage, 1 = 1 Bed / Single Room, 2 = 2 Bed, etc.), used with
    // originAddress.propertyType to calculate estimatedCubicFeet on the
    // backend - see RfqService.calculateEstimatedCubicFeet. Defaults to 0
    // (matching the rfqs.rooms_to_move column default) when omitted.
    @NotNull
    @PositiveOrZero
    private Integer roomsToMove;

    // Customer can indicate they're open to shifting moveDate by a couple of
    // days; defaults to false (not flexible) when omitted.
    private boolean isFlexibleDate;

    private String notes;

    @Valid
    private List<SpecialtyItem> specialtyItems;

    // Optional extra service codes the customer selected (e.g.
    // "ASSEMBLY_DISASSEMBLY"), resolved/validated against the
    // additional_services catalog in RfqService.resolveAdditionalServices;
    // defaults to an empty set when omitted.
    private List<String> additionalServices;

    // S3 object keys collected from the wizard's presign-and-upload steps,
    // submitted together at final RFQ creation so photos are attached
    // atomically with the RFQ record. Order in this list fixes displayOrder.
    private List<String> s3ObjectKeys;
}

