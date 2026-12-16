package com.lycheetech.movingapi.lookup.geo.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class GeographySubAreaResponse {
    private Long id;
    /** Stable code, e.g. "NORTH_YORK". */
    private String name;
    private String displayName;
}
