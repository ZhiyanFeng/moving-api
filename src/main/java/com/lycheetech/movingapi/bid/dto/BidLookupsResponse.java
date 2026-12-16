package com.lycheetech.movingapi.bid.dto;

import com.lycheetech.movingapi.bid.PricingType;
import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * Reference data the frontend needs to render the "place a bid" form:
 * selectable truck types and the valid (category, unitType) combinations
 * for line items. Categories/units are intentionally not exposed as full
 * enum lists since several ChargeCategory values have no valid unitType
 * yet (see categoryUnitRules, enforced by fk_valid_category_unit) — the
 * frontend should derive its category/unit dropdowns from
 * categoryUnitRules alone. Returned by GET /api/v1/bids/lookups.
 */
@Data
@Builder
public class BidLookupsResponse {
    private List<PricingType> pricingTypes;
    private List<TruckTypeResponse> truckTypes;
    private List<CategoryUnitRuleResponse> categoryUnitRules;
}
