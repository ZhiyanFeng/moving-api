package com.lycheetech.movingapi.bid.dto;

import com.lycheetech.movingapi.bid.ChargeCategory;
import com.lycheetech.movingapi.bid.ChargeUnit;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
public class BidLineItemResponse {
    private UUID id;
    private ChargeCategory category;
    private String label;
    private ChargeUnit unitType;
    private BigDecimal quantity;
    private Integer unitPriceCents;
    private Boolean isConditional;
}
