package com.lycheetech.movingapi.bid;

/**
 * Mirrors the Postgres native enum type charge_unit_enum. Describes how a
 * {@link BidLineItem}'s quantity is priced (e.g. per flight of stairs, per
 * item, flat fee).
 */
public enum ChargeUnit {
    FLAT,
    HOURLY,
    PER_FLIGHT,
    PER_ITEM,
    PER_KM
}
