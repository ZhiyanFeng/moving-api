package com.lycheetech.movingapi.bid;

/**
 * Mirrors the Postgres native enum type charge_category_enum. Categorizes
 * an itemized extra charge on a bid (see {@link BidLineItem}). Valid
 * (category, unitType) combinations are constrained by
 * {@link CategoryUnitRule} / the DB's fk_valid_category_unit constraint.
 */
public enum ChargeCategory {
    STAIRS,
    LONG_CARRY,
    HEAVY_ITEM,
    PACKING_SUPPLIES,
    DISASSEMBLY,
    FUEL_MILEAGE,
    INSURANCE_UPGRADE,
    OTHER
}
