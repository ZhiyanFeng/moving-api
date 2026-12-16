package com.lycheetech.movingapi.lookup.geo.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class GeographySubdivisionResponse {
    private Long id;
    /** Province/state code, e.g. "ON". */
    private String code;
    private String name;
    private List<GeographyMetroAreaResponse> metroAreas;
}
