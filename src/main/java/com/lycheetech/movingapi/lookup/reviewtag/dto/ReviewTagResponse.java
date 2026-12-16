package com.lycheetech.movingapi.lookup.reviewtag.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ReviewTagResponse {
    private Long id;
    private String code;
    private String label;
    private String sentiment;
}
