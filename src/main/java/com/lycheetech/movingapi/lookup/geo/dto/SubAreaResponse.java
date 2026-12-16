package com.lycheetech.movingapi.lookup.geo.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class SubAreaResponse {
    private Long id;
    /** Stable code, e.g. "NORTH_YORK". */
    private String name;
    /** Human-readable label, e.g. "North York region". */
    private String displayName;
    private Long metroAreaId;
    private String metroAreaName;
    private String metroAreaDisplayName;
}
