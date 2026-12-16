package com.lycheetech.movingapi.mover;

import com.lycheetech.movingapi.lookup.geo.SubArea;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import jakarta.persistence.Column;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Association row between a {@link Mover} and a {@link SubArea} it services.
 * Carries {@code acceptsLongDistance}, a single mover-wide flag that is
 * denormalized onto every row for that mover (see
 * {@code MoverService#isProfileComplete} callers for how it's kept uniform).
 */
@Entity
@Table(name = "mover_service_areas")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MoverServiceArea {

    @EmbeddedId
    @Builder.Default
    private MoverServiceAreaId id = new MoverServiceAreaId();

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("moverId")
    @JoinColumn(name = "mover_id")
    private Mover mover;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("subAreaId")
    @JoinColumn(name = "sub_area_id")
    private SubArea subArea;

    @Builder.Default
    @Column(name = "accepts_long_distance", nullable = false)
    private boolean acceptsLongDistance = false;
}
