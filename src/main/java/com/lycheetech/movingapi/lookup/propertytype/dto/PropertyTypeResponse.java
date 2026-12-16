package com.lycheetech.movingapi.lookup.propertytype.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PropertyTypeResponse {

    private Long id;
    private String slug;
    private String displayName;
    private Integer baseCubicFeet;
    private boolean askElevator;
    private Integer displayOrder;
    private boolean isActive;
}
