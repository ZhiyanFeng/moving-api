package com.lycheetech.movingapi.lookup.movescope;

import com.lycheetech.movingapi.common.exception.ResourceNotFoundException;
import com.lycheetech.movingapi.lookup.movescope.dto.MoveScopeResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Read-only lookup service: move scopes are seeded via migration
 * (V2__populate_lookup_data.sql) rather than created/updated by end users.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MoveScopeService {

    private final MoveScopeRepository repository;

    public List<MoveScopeResponse> findAll() {
        return repository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    public MoveScopeResponse findById(Long id) {
        return toResponse(getOrThrow(id));
    }

    public MoveScopeResponse findBySlug(String slug) {
        return toResponse(repository.findBySlug(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Move scope not found: " + slug)));
    }

    public List<MoveScopeResponse> findByMovingServiceId(Long movingServiceId) {
        return repository.findAllByMovingServiceIdAndIsActiveTrueOrderByDisplayOrderAsc(movingServiceId).stream()
                .map(this::toResponse)
                .toList();
    }

    private MoveScope getOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Move scope not found: " + id));
    }

    private MoveScopeResponse toResponse(MoveScope entity) {
        return MoveScopeResponse.builder()
                .id(entity.getId())
                .movingServiceId(entity.getMovingService().getId())
                .movingServiceCode(entity.getMovingService().getCode())
                .slug(entity.getSlug())
                .displayName(entity.getDisplayName())
                .category(entity.getCategory())
                .sectionName(entity.getSectionName())
                .roomCount(entity.getRoomCount())
                .isBasement(entity.isBasement())
                .estimatedCubicFeet(entity.getEstimatedCubicFeet())
                .displayOrder(entity.getDisplayOrder())
                .isActive(entity.isActive())
                .build();
    }
}
