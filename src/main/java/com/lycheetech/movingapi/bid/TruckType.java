package com.lycheetech.movingapi.bid;

import jakarta.persistence.*;
import lombok.*;

/**
 * Fixed catalog of truck sizes a mover can offer on a bid (see
 * {@link BidTruck}). Seeded in V2__populate_lookup_data.sql; not intended to
 * be created/edited via the API.
 */
@Entity
@Table(name = "truck_types")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TruckType {

    @Id
    @Column(length = 30)
    private String code;

    @Column(name = "display_name", nullable = false, length = 60)
    private String displayName;

    @Column(name = "capacity_cuft")
    private Integer capacityCuft;

    @Column(name = "recommended_for", length = 80)
    private String recommendedFor;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    @Column(name = "sort_order", nullable = false)
    @Builder.Default
    private Integer sortOrder = 0;
}
