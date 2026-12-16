package com.lycheetech.movingapi.bid;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

/**
 * Defines which {@link ChargeUnit} values are valid/default for a given
 * {@link ChargeCategory}. Enforced on {@link BidLineItem} via the DB's
 * fk_valid_category_unit composite foreign key, so a line item can only be
 * created with a (category, unitType) pair that exists here. Seeded in
 * V2__populate_lookup_data.sql.
 */
@Entity
@Table(name = "category_unit_rules")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CategoryUnitRule {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false, columnDefinition = "charge_category_enum")
    private ChargeCategory category;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "unit_type", nullable = false, columnDefinition = "charge_unit_enum")
    private ChargeUnit unitType;

    @Column(name = "is_default", nullable = false)
    @Builder.Default
    private Boolean isDefault = false;

    @Column(name = "allow_conditional", nullable = false)
    @Builder.Default
    private Boolean allowConditional = true;

    @Column(name = "sort_order", nullable = false)
    @Builder.Default
    private Integer sortOrder = 0;
}
