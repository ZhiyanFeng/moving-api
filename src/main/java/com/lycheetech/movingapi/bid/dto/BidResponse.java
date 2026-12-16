package com.lycheetech.movingapi.bid.dto;

import com.lycheetech.movingapi.bid.PricingType;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
public class BidResponse {
    private UUID id;
    private UUID moverId;
    private String moverName;
    private UUID rfqId;
    private String status;
    private PricingType pricingType;
    private Integer basePriceCents;
    private Integer minHours;
    private Integer crewSize;
    private String details;
    private List<BidTruckResponse> trucks;
    private List<BidLineItemResponse> lineItems;
    private LocalDateTime createdAt;
}
