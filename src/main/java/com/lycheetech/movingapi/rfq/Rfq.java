package com.lycheetech.movingapi.rfq;

import com.lycheetech.movingapi.common.audit.BaseEntity;
import com.lycheetech.movingapi.lookup.additionalservice.AdditionalService;
import com.lycheetech.movingapi.lookup.geo.MetroArea;
import com.lycheetech.movingapi.lookup.movingservice.MovingService;
import com.lycheetech.movingapi.rfq.dto.RfqAddress;
import com.lycheetech.movingapi.rfq.dto.SpecialtyItem;
import com.lycheetech.movingapi.user.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "rfqs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
// Soft delete: lets a customer remove a stale RFQ without destroying bid
// history tied to it.
@SQLDelete(sql = "UPDATE rfqs SET deleted_at = now() WHERE id = ?")
@SQLRestriction("deleted_at IS NULL")
public class Rfq extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "service_id")
    private MovingService service;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "status_id", nullable = false)
    private RfqStatus status;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "origin_address", nullable = false, columnDefinition = "jsonb")
    private RfqAddress originAddress;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "destination_address", nullable = false, columnDefinition = "jsonb")
    private RfqAddress destinationAddress;

    // Resolved once at create/update time from originAddress.city (see
    // GeographyResolutionService); null if the city has no known alias.
    // Used to match movers by their serviced sub-areas' metro area without
    // parsing addresses at query time.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "origin_metro_area_id")
    private MetroArea originMetroArea;

    @Column(name = "move_date", nullable = false)
    private LocalDate moveDate;

    // Customer-selected preferred time of day for the move - see TimeWindow.
    @Enumerated(EnumType.STRING)
    @Column(name = "time_window", nullable = false, length = 20)
    private TimeWindow timeWindow;

    // Customer-selected move size (0 = Studio/Few Specific Items/Storage,
    // 1 = 1 Bed/Single Room, 2 = 2 Bed, etc.) - see
    // RfqService.calculateEstimatedCubicFeet.
    @Column(name = "rooms_to_move", nullable = false)
    @Builder.Default
    private Integer roomsToMove = 0;

    // Backend-calculated truck/crew sizing estimate; never accepted from the
    // client directly, always recomputed on create/update.
    @Column(name = "estimated_cubic_feet", nullable = false)
    @Builder.Default
    private Integer estimatedCubicFeet = 0;

    // Lets the customer signal they can shift the move date by a few days if
    // it helps match with a mover, without changing the requested moveDate.
    @Column(name = "is_flexible_date", nullable = false)
    @Builder.Default
    private boolean isFlexibleDate = false;

    private String notes;

    // Ad-hoc items needing special handling (e.g. piano, pool table), captured
    // as free-form JSON since there is no inventory catalog table backing this.
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "specialty_items", nullable = false, columnDefinition = "jsonb")
    @Builder.Default
    private List<SpecialtyItem> specialtyItems = new ArrayList<>();

    // Optional extra services selected from the additional_services catalog
    // (e.g. Assembly & Disassembly), restricted to those mapped to this
    // RFQ's service in moving_service_additional_services - see
    // RfqService.resolveAdditionalServices.
    @Builder.Default
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "rfq_additional_services",
            joinColumns = @JoinColumn(name = "rfq_id"),
            inverseJoinColumns = @JoinColumn(name = "additional_service_id"))
    private Set<AdditionalService> additionalServices = new HashSet<>();

    // Driving distance fetched once from the Google Distance Matrix API at
    // create/update time; null if coordinates are missing or the API call fails.
    @Column(name = "estimated_distance_km", precision = 10, scale = 2)
    private BigDecimal estimatedDistanceKm;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    // Child photos, stitched in atomically at RFQ creation from presigned S3
    // uploads (see RfqService.create) or added later via the photo endpoints.
    // Owning side is RfqPhoto.rfq; cascade+orphanRemoval keep both in sync so
    // deleting an RFQ (or removing it from this list) cleans up its photos.
    @OneToMany(mappedBy = "rfq", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("displayOrder ASC")
    @Builder.Default
    private List<RfqPhoto> photos = new ArrayList<>();

    public void addPhoto(RfqPhoto photo) {
        photo.setRfq(this);
        this.photos.add(photo);
    }
}

