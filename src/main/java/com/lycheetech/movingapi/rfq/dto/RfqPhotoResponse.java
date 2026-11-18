package com.lycheetech.movingapi.rfq.dto;

import lombok.Builder;
import lombok.Data;

import java.util.UUID;

@Data
@Builder
public class RfqPhotoResponse {
    private UUID id;
    private String s3ObjectKey;
    private Short displayOrder;
}
