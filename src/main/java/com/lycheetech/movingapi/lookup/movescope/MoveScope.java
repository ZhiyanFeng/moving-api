package com.lycheetech.movingapi.lookup.movescope;

import com.lycheetech.movingapi.common.audit.TimestampedEntity;
import com.lycheetech.movingapi.lookup.movingservice.MovingService;
import jakarta.persistence.*;
import lombok.*;

/**
 * Represents the fixed catalog of scopes a move can fall into within a given
 * moving service (e.g. '3-bedroom-house' under Residential Moving,
 * 'single-room-dorm' under Small Moving), used to estimate move size and
 * pricing.
 */
@Entity
@Table(name = "move_scopes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MoveScope extends TimestampedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "moving_service_id", nullable = false)
    private MovingService movingService;

    @Column(nullable = false, unique = true)
    private String slug;

    @Column(name = "display_name", nullable = false)
    private String displayName;

    @Column(nullable = false)
    private String category;

    @Column(name = "section_name", nullable = false)
    private String sectionName;

    @Column(name = "room_count", nullable = false)
    @Builder.Default
    private Integer roomCount = 0;

    @Column(name = "is_basement", nullable = false)
    @Builder.Default
    private boolean isBasement = false;

    @Column(name = "estimated_cubic_feet", nullable = false)
    private Integer estimatedCubicFeet;

    @Column(name = "display_order", nullable = false)
    @Builder.Default
    private Integer displayOrder = 0;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean isActive = true;
}
