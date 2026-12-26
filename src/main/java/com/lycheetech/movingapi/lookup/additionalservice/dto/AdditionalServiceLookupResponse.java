package com.lycheetech.movingapi.lookup.additionalservice.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * Entry in the additional-services catalog returned by the RFQ "create"
 * wizard's lookups endpoint. applicableServices lists the moving_services
 * codes (e.g. "RESIDENTIAL_MOVING") this add-on may be selected for, so the
 * frontend can filter/gray out options based on the service the customer
 * already picked.
 */
@Data
@Builder
public class AdditionalServiceLookupResponse {
    private String value;
    private String label;
    private List<String> applicableServices;
}
