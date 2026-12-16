package com.lycheetech.movingapi.lookup.geo;

import com.lycheetech.movingapi.lookup.geo.dto.GeographyCountryResponse;
import com.lycheetech.movingapi.lookup.geo.dto.GeographyMetroAreaResponse;
import com.lycheetech.movingapi.lookup.geo.dto.GeographySubAreaResponse;
import com.lycheetech.movingapi.lookup.geo.dto.GeographySubdivisionResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Builds the full active Country -> Subdivision -> MetroArea -> SubArea tree
 * used by the frontend's cascading location picker.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GeographyService {

    private final CountryRepository countryRepository;
    private final SubdivisionRepository subdivisionRepository;
    private final MetroAreaRepository metroAreaRepository;
    private final SubAreaRepository subAreaRepository;

    public List<GeographyCountryResponse> findAll() {
        Map<Long, List<GeographySubAreaResponse>> subAreasByMetroAreaId = subAreaRepository.findAllActiveWithMetroArea().stream()
                .collect(Collectors.groupingBy(
                        sa -> sa.getMetroArea().getId(),
                        LinkedHashMap::new,
                        Collectors.mapping(GeographyService::toSubAreaResponse, Collectors.toList())));

        Map<Long, List<GeographyMetroAreaResponse>> metroAreasBySubdivisionId = metroAreaRepository.findAllActiveWithSubdivision().stream()
                .collect(Collectors.groupingBy(
                        m -> m.getSubdivision().getId(),
                        LinkedHashMap::new,
                        Collectors.mapping(
                                m -> toMetroAreaResponse(m, subAreasByMetroAreaId.getOrDefault(m.getId(), List.of())),
                                Collectors.toList())));

        Map<Long, List<GeographySubdivisionResponse>> subdivisionsByCountryId = subdivisionRepository.findAllActiveWithCountry().stream()
                .collect(Collectors.groupingBy(
                        sd -> sd.getCountry().getId(),
                        LinkedHashMap::new,
                        Collectors.mapping(
                                sd -> toSubdivisionResponse(sd, metroAreasBySubdivisionId.getOrDefault(sd.getId(), List.of())),
                                Collectors.toList())));

        return countryRepository.findAllByIsActiveTrueOrderByName().stream()
                .map(c -> toCountryResponse(c, subdivisionsByCountryId.getOrDefault(c.getId(), List.of())))
                .toList();
    }

    private static GeographyCountryResponse toCountryResponse(Country c, List<GeographySubdivisionResponse> subdivisions) {
        return GeographyCountryResponse.builder()
                .id(c.getId())
                .code(c.getCode())
                .name(c.getName())
                .subdivisions(subdivisions)
                .build();
    }

    private static GeographySubdivisionResponse toSubdivisionResponse(Subdivision sd, List<GeographyMetroAreaResponse> metroAreas) {
        return GeographySubdivisionResponse.builder()
                .id(sd.getId())
                .code(sd.getCode())
                .name(sd.getName())
                .metroAreas(metroAreas)
                .build();
    }

    private static GeographyMetroAreaResponse toMetroAreaResponse(MetroArea m, List<GeographySubAreaResponse> subAreas) {
        return GeographyMetroAreaResponse.builder()
                .id(m.getId())
                .name(m.getName())
                .displayName(SubAreaService.displayName(m.getName(), m.getDescription()))
                .subAreas(subAreas)
                .build();
    }

    private static GeographySubAreaResponse toSubAreaResponse(SubArea sa) {
        return GeographySubAreaResponse.builder()
                .id(sa.getId())
                .name(sa.getName())
                .displayName(SubAreaService.displayName(sa.getName(), sa.getDescription()))
                .build();
    }
}
