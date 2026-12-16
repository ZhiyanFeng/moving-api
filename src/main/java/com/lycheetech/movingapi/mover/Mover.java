package com.lycheetech.movingapi.mover;

import com.lycheetech.movingapi.common.audit.BaseEntity;
import com.lycheetech.movingapi.lookup.movingservice.MovingService;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "movers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
// Soft delete: a mover with bid/move history must not be hard-deleted.
@SQLDelete(sql = "UPDATE movers SET deleted_at = now() WHERE id = ?")
@SQLRestriction("deleted_at IS NULL")
public class Mover extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "firebase_uid", nullable = false, length = 128)
    private String firebaseUid;

    @Column(nullable = false)
    private String name;

    @Column(name = "company_name")
    private String companyName;

    @Column(nullable = false)
    private String email;

    @Column(name = "phone_number")
    private String phoneNumber;

    private String address;
    private String description;

    @Column(name = "avatar_url")
    private String avatarUrl;

    @Column(name = "vehicle_url")
    private String vehicleUrl;

    // True once the mover has added at least one service area and one moving
    // service (the onboarding steps a "Save & Finish Later" exit can skip).
    @Column(name = "profile_completed", nullable = false)
    @Builder.Default
    private boolean profileCompleted = false;

    // Per-sub-area association rows (see MoverServiceArea), each carrying the
    // mover-wide acceptsLongDistance flag. mappedBy + orphanRemoval: mutate
    // this collection in place (clear()/addAll()), never replace the reference.
    @OneToMany(mappedBy = "mover", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private Set<MoverServiceArea> serviceAreas = new HashSet<>();

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "mover_services",
            joinColumns = @JoinColumn(name = "mover_id"),
            inverseJoinColumns = @JoinColumn(name = "service_id")
    )
    @Builder.Default
    private Set<MovingService> services = new HashSet<>();

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    // Denormalized rating cache recomputed by MoverReviewService whenever a
    // review is created, so mover search/sort never has to aggregate
    // mover_reviews on every read. Null means "no reviews yet" (as opposed
    // to a 0 rating), distinguishing an unrated new mover.
    @Column(name = "average_rating", precision = 3, scale = 2)
    private BigDecimal averageRating;

    @Column(name = "review_count", nullable = false)
    @Builder.Default
    private Integer reviewCount = 0;
}

