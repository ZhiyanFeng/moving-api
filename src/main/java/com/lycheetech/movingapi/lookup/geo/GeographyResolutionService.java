package com.lycheetech.movingapi.lookup.geo;

import com.lycheetech.movingapi.rfq.dto.RfqAddress;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Optional;

/**
 * Resolves an RFQ's free-form address (captured as JSONB, see
 * {@link RfqAddress}) down to one of the curated {@link MetroArea} rows, so
 * movers can later be matched against an RFQ by metro area without parsing
 * addresses at query time.
 *
 * <p>Resolution is keyed purely on the Google-geocoded city name
 * ({@code RfqAddress.city}, i.e. Google's "locality") against
 * {@code metro_area_city_aliases} - no postal-code or boundary-polygon data
 * is needed at this (metro, not neighborhood) granularity.
 *
 * <p>Fails soft: if the city is missing or has no known alias, an empty
 * {@link Optional} is returned rather than throwing, so RFQ creation is
 * never blocked by this resolution step (see RfqService).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class GeographyResolutionService {

    private final MetroAreaCityAliasRepository metroAreaCityAliasRepository;

    public Optional<MetroArea> resolveMetroArea(RfqAddress address) {
        if (address == null || address.getCity() == null || address.getCity().isBlank()) {
            log.debug("No city on address; skipping metro area resolution");
            return Optional.empty();
        }

        String normalizedCity = normalize(address.getCity());
        Optional<MetroArea> metroArea = metroAreaCityAliasRepository.findByCityName(normalizedCity)
                .map(MetroAreaCityAlias::getMetroArea);

        if (metroArea.isEmpty()) {
            log.warn("No metro area alias found for city '{}'; leaving origin metro area null", address.getCity());
        }
        return metroArea;
    }

    private String normalize(String city) {
        return city.trim().toLowerCase(Locale.ROOT);
    }
}
