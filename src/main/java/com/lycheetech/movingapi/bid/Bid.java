package com.lycheetech.movingapi.bid;

import com.lycheetech.movingapi.common.audit.BaseEntity;
import com.lycheetech.movingapi.mover.Mover;
import com.lycheetech.movingapi.rfq.Rfq;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "bids")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Bid extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mover_id", nullable = false)
    private Mover mover;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rfq_id", nullable = false)
    private Rfq rfq;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "status_id", nullable = false)
    private BidStatus status;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "pricing_type", nullable = false, columnDefinition = "bid_pricing_type")
    private PricingType pricingType;

    @Column(name = "base_price_cents", nullable = false)
    private Integer basePriceCents;

    // Only meaningful when pricingType = HOURLY; DB CHECK constraint enforces
    // it stays 0 for FIXED bids.
    @Column(name = "min_hours", nullable = false)
    @Builder.Default
    private Integer minHours = 0;

    @Column(name = "crew_size", nullable = false)
    private Integer crewSize;

    private String details;

    // Trucks the mover is offering (see bid_trucks) and itemized extra
    // charges (see bid_line_items) on top of basePriceCents. Owned by Bid:
    // replaced wholesale on update via orphanRemoval, since both are
    // simple child collections with no independent lifecycle.
    @OneToMany(mappedBy = "bid", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<BidTruck> trucks = new ArrayList<>();

    @OneToMany(mappedBy = "bid", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<BidLineItem> lineItems = new ArrayList<>();
}

