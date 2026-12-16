package com.lycheetech.movingapi.lookup.propertytype;

import com.lycheetech.movingapi.common.audit.TimestampedEntity;
import jakarta.persistence.*;
import lombok.*;

/**
 * Fixed catalog of dwelling/property classifications shared across all
 * moving services (e.g. 'house', 'apartment'), used to drive per-stop
 * access questions (askElevator) and backend cubic-feet estimation
 * (baseCubicFeet) - see RfqService.calculateEstimatedCubicFeet.
 */
@Entity
@Table(name = "property_types")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PropertyType extends TimestampedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String slug;

    @Column(name = "display_name", nullable = false)
    private String displayName;

    @Column(name = "base_cubic_feet", nullable = false)
    private Integer baseCubicFeet;

    @Column(name = "ask_elevator", nullable = false)
    @Builder.Default
    private boolean askElevator = false;

    @Column(name = "display_order", nullable = false)
    @Builder.Default
    private Integer displayOrder = 0;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean isActive = true;
}
