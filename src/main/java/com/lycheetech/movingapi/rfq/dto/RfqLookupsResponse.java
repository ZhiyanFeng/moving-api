package com.lycheetech.movingapi.rfq.dto;

import com.lycheetech.movingapi.address.ParkingType;
import com.lycheetech.movingapi.lookup.additionalservice.dto.AdditionalServiceLookupResponse;
import com.lycheetech.movingapi.lookup.geo.dto.GeographyCountryResponse;
import com.lycheetech.movingapi.lookup.movingservice.dto.MovingServiceResponse;
import com.lycheetech.movingapi.lookup.propertytype.dto.PropertyTypeResponse;
import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * Reference data the frontend needs to bootstrap the "create RFQ" wizard in
 * a single round trip: moving services, the fixed parking classification
 * enum, the property type catalog (for the pickup & route step), and the
 * full location picker tree. Intentionally excludes sub-areas since that's
 * a dependent lookup filtered by the metro area the customer picks
 * mid-wizard (see GET /api/v1/sub-areas?metroAreaId=). Returned by
 * GET /api/v1/rfqs/lookups.
 */
@Data
@Builder
public class RfqLookupsResponse {
    private List<MovingServiceResponse> movingServices;
    private List<ParkingType> parkingTypes;
    private List<PropertyTypeResponse> propertyTypes;
    private List<GeographyCountryResponse> geography;
    private List<AdditionalServiceLookupResponse> additionalServices;
}

