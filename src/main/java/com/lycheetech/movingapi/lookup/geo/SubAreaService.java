package com.lycheetech.movingapi.lookup.geo;

import com.lycheetech.movingapi.lookup.geo.dto.SubAreaResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SubAreaService {

    private final SubAreaRepository subAreaRepository;

    /** Active sub-areas in active metro areas, optionally limited to one metro area. */
    public List<SubAreaResponse> findActive(Long metroAreaId) {
        List<SubArea> areas = metroAreaId == null
                ? subAreaRepository.findAllActiveWithMetroArea()
                : subAreaRepository.findActiveByMetroAreaIdWithMetroArea(metroAreaId);
        return areas.stream().map(SubAreaService::toResponse).toList();
    }

    static SubAreaResponse toResponse(SubArea area) {
        MetroArea metro = area.getMetroArea();
        return SubAreaResponse.builder()
                .id(area.getId())
                .name(area.getName())
                .displayName(displayName(area.getName(), area.getDescription()))
                .metroAreaId(metro.getId())
                .metroAreaName(metro.getName())
                .metroAreaDisplayName(displayName(metro.getName(), metro.getDescription()))
                .build();
    }

    /** Prefers the seeded description; falls back to "NORTH_YORK" -> "North York". */
    static String displayName(String code, String description) {
        if (description != null && !description.isBlank()) return description;
        return Arrays.stream(code.split("_"))
                .filter(s -> !s.isEmpty())
                .map(s -> s.charAt(0) + s.substring(1).toLowerCase())
                .collect(Collectors.joining(" "));
    }
}
