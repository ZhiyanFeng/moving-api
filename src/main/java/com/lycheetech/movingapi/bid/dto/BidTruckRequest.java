package com.lycheetech.movingapi.bid.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class BidTruckRequest {

    @NotBlank
    private String truckTypeCode;

    @Positive
    private Integer quantity;
}
