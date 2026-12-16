package com.lycheetech.movingapi.rfq.dto;

import lombok.Builder;
import lombok.Data;

import java.util.UUID;

@Data
@Builder
public class RfqPhotoResponse {
    private UUID id;
    private String s3ObjectKey;
    // Short-lived presigned GET URL for displaying the photo; null if it
    // couldn't be generated.
    private String url;
    private Short displayOrder;
}
