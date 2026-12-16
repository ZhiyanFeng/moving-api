package com.lycheetech.movingapi.bid.dto;

import com.lycheetech.movingapi.bid.ChargeCategory;
import com.lycheetech.movingapi.bid.ChargeUnit;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class CategoryUnitRuleResponse {
    private ChargeCategory category;
    private ChargeUnit unitType;
    private Boolean isDefault;
    private Boolean allowConditional;
    private Integer sortOrder;
}
