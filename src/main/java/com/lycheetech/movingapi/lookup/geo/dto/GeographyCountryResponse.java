package com.lycheetech.movingapi.lookup.geo.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class GeographyCountryResponse {
    private Long id;
    /** ISO country code, e.g. "CA". */
    private String code;
    private String name;
    private List<GeographySubdivisionResponse> subdivisions;
}
