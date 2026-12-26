package com.lycheetech.movingapi.rfq.dto;

import lombok.Builder;
import lombok.Data;

/**
 * Resolved additional service selected on an RFQ, returned in RfqResponse
 * (code + label only - applicableServices is lookup-endpoint-only metadata,
 * not relevant once a selection has been made and validated).
 */
@Data
@Builder
public class RfqAdditionalServiceResponse {
    private String code;
    private String label;
}
