package com.lycheetech.movingapi.bid.dto;

import com.lycheetech.movingapi.bid.ChargeCategory;
import com.lycheetech.movingapi.bid.ChargeUnit;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class BidLineItemRequest {

    @NotNull
    private ChargeCategory category;

    @NotBlank
    private String label;

    @NotNull
    private ChargeUnit unitType;

    @Positive
    private BigDecimal quantity;

    @NotNull
    @PositiveOrZero
    private Integer unitPriceCents;

    private Boolean isConditional;
}
