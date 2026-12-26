package com.lycheetech.movingapi.lookup.additionalservice;

import com.lycheetech.movingapi.common.audit.BaseEntity;
import com.lycheetech.movingapi.lookup.movingservice.MovingService;
import jakarta.persistence.*;
import lombok.*;

import java.util.HashSet;
import java.util.Set;

/**
 * Catalog of optional extra services a customer can select on an RFQ (e.g.
 * furniture assembly/disassembly, packing help). Replaces the old
 * AdditionalServiceType enum / rfqs.additional_services JSONB column with a
 * normalized lookup table, so which moving_services each add-on applies to
 * (see movingServices) and which add-ons a given RFQ selected (see
 * Rfq.additionalServices) can both be enforced and queried in SQL.
 */
@Entity
@Table(name = "additional_services")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdditionalService extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String code;

    @Column(nullable = false, length = 100)
    private String label;

    @Builder.Default
    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    @Builder.Default
    @Column(name = "display_order", nullable = false)
    private int displayOrder = 0;

    // moving_services this add-on can be selected for (e.g. Assembly &
    // Disassembly is only offered on Residential/Small Moving RFQs) - see
    // moving_service_additional_services.
    @Builder.Default
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "moving_service_additional_services",
            joinColumns = @JoinColumn(name = "additional_service_id"),
            inverseJoinColumns = @JoinColumn(name = "moving_service_id"))
    private Set<MovingService> movingServices = new HashSet<>();
}
