package com.lycheetech.movingapi.lookup.geo.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class GeographyMetroAreaResponse {
    private Long id;
    /** Stable code, e.g. "GREATER_TORONTO_AREA". */
    private String name;
    private String displayName;
    private List<GeographySubAreaResponse> subAreas;
}
