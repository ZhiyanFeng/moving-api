package com.lycheetech.movingapi.bid.dto;

import com.lycheetech.movingapi.bid.PricingType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.util.List;
import java.util.UUID;

@Data
public class BidRequest {

    @NotNull
    private UUID moverId;

    @NotNull
    private UUID rfqId;

    // Optional: defaults to PENDING on create and is left unchanged on update
    // when omitted, so clients don't need to know bid_statuses ids.
    private Long statusId;

    @NotNull
    private PricingType pricingType;

    @NotNull
    @Positive
    private Integer basePriceCents;

    @Min(0)
    private Integer minHours;

    @NotNull
    @Positive
    private Integer crewSize;

    private String details;

    // Trucks the mover is offering; replaces the bid's full truck list on
    // update. Optional: omitted/empty means no trucks specified.
    @Valid
    private List<BidTruckRequest> trucks;

    // Itemized extra charges on top of basePriceCents; replaces the bid's
    // full line-item list on update. Optional: omitted/empty means none.
    @Valid
    private List<BidLineItemRequest> lineItems;
}
