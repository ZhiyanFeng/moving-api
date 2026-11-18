package com.lycheetech.movingapi.rfq.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class RfqPhotoBatchRequest {

    @NotEmpty
    @Valid
    private List<RfqPhotoRequest> photos;
}
