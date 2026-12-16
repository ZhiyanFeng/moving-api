package com.lycheetech.movingapi.bid.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class TruckTypeResponse {
    private String code;
    private String displayName;
    private Integer capacityCuft;
    private String recommendedFor;
    private Integer sortOrder;
}
