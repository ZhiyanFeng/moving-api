package com.lycheetech.movingapi.lookup.geo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Maps a Google-geocoded city name (e.g. the "locality" returned for an
 * {@code RfqAddress}) to the {@link MetroArea} it belongs to. See
 * {@link GeographyResolutionService}. {@code cityName} is the primary key
 * and is always stored lowercase/trimmed so lookups are case-insensitive.
 */
@Entity
@Table(name = "metro_area_city_aliases")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MetroAreaCityAlias {

    @Id
    @Column(name = "city_name")
    private String cityName;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "metro_area_id", nullable = false)
    private MetroArea metroArea;
}
