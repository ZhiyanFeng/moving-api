package com.lycheetech.movingapi.rfq;

/**
 * Optional extra services a customer can select for an RFQ (e.g. furniture
 * disassembly, packing help), persisted as a JSONB array on
 * rfqs.additional_services alongside the fixed set of options shown on the
 * frontend's "Extra Services" step.
 */
public enum AdditionalServiceType {
    FURNITURE_DISASSEMBLY,
    PACKING_HELP,
    MOVING_BLANKETS,
    BOXES_SUPPLIES
}
