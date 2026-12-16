package com.lycheetech.movingapi.bid;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

/**
 * A truck a mover is offering to bring for a bid, selected from the fixed
 * {@link TruckType} catalog. A bid can list more than one truck (e.g. 2x
 * cargo van), but at most one row per truck type (uq_bid_truck_type).
 */
@Entity
@Table(name = "bid_trucks")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BidTruck {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bid_id", nullable = false)
    private Bid bid;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "truck_type_code", nullable = false)
    private TruckType truckType;

    @Column(nullable = false)
    @Builder.Default
    private Integer quantity = 1;
}
