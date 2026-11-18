package com.lycheetech.movingapi.lookup.movescope.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class MoveScopeResponse {

    private Long id;
    private Long movingServiceId;
    private String movingServiceCode;
    private String slug;
    private String displayName;
    private String category;
    private String sectionName;
    private Integer roomCount;
    private boolean isBasement;
    private Integer estimatedCubicFeet;
    private Integer displayOrder;
    private boolean isActive;
}
