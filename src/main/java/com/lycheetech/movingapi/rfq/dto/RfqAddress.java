package com.lycheetech.movingapi.rfq.dto;

import com.lycheetech.movingapi.address.ParkingType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Structured snapshot of an address, stored as JSONB on the rfqs table
 * (origin_address / destination_address). Reused as-is for the request
 * payload, the persisted entity attribute, and the response DTO.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RfqAddress {

    @NotBlank
    private String formattedAddress;

    private String placeId;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private String unitApartmentNumber;
    private String city;
    private String stateProvince;
    private String postalCode;
    private String country;

    // Access details for crew/truck sizing and STAIRS/LONG_CARRY bid
    // pricing. hasElevator only meaningful when the unit is on an upper
    // floor (e.g. apartment/condo); null/omitted for ground-floor houses.
    private Boolean hasElevator;

    // Flights of stairs to carry items if there's no elevator (or it's
    // out of service); 0 for ground-floor/no-stairs access.
    @PositiveOrZero
    private Integer stairsFlights;

    // Fixed parking classification for crew/truck sizing and pricing.
    private ParkingType parkingType;

    // Free-form extra detail (e.g. a 2-hour street limit, or a permit
    // requirement) that doesn't fit the fixed parkingType classification.
    private String parkingNotes;

    // Dwelling classification for this specific stop (e.g. 'apartment' for
    // the origin, 'storage' for the destination); must be an active slug in
    // property_types, validated in RfqService. Drives both hasElevator's
    // requirement (see PropertyType.askElevator) and the RFQ-level
    // estimatedCubicFeet calculation (origin side only).
    @NotBlank
    private String propertyType;

    // Backend-populated snapshot of property_types.display_name for the
    // resolved propertyType slug above; never trust a client-supplied value,
    // always overwritten by RfqService on create/update.
    private String propertyDisplayName;
}


