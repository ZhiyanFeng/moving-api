package com.lycheetech.movingapi.rfq;

/**
 * Customer-selected preferred time of day for the move, stored on
 * rfqs.time_window (VARCHAR with a matching CHECK constraint - see
 * V6__add_additional_services_catalog_and_time_window.sql).
 */
public enum TimeWindow {
    MORNING,
    AFTERNOON,
    EVENING
}
