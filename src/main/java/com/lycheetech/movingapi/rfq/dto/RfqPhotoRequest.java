package com.lycheetech.movingapi.rfq.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RfqPhotoRequest {

    @NotBlank
    private String s3ObjectKey;

    private Short displayOrder;
}
