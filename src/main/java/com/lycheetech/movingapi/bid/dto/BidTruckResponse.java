package com.lycheetech.movingapi.bid.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class BidTruckResponse {
    private String truckTypeCode;
    private String truckTypeDisplayName;
    private Integer quantity;
}
