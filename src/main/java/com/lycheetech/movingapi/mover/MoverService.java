package com.lycheetech.movingapi.mover;
import com.lycheetech.movingapi.common.exception.BadRequestException;
import com.lycheetech.movingapi.common.exception.ResourceNotFoundException;
import com.lycheetech.movingapi.lookup.geo.SubArea;
import com.lycheetech.movingapi.lookup.geo.SubAreaRepository;
import com.lycheetech.movingapi.lookup.movingservice.MovingService;
import com.lycheetech.movingapi.lookup.movingservice.MovingServiceRepository;
import com.lycheetech.movingapi.mover.dto.MoverRegisterRequest;
import com.lycheetech.movingapi.mover.dto.MoverRequest;
import com.lycheetech.movingapi.mover.dto.MoverResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
@Service
@RequiredArgsConstructor
public class MoverService {
    private final MoverRepository moverRepository;
    private final SubAreaRepository subAreaRepository;
    private final MovingServiceRepository movingServiceRepository;
    public List<MoverResponse> findAll() {
        return moverRepository.findAll().stream().map(this::toResponse).toList();
    }
    public MoverResponse findById(UUID id) {
        return toResponse(getOrThrow(id));
    }
    public MoverResponse findByFirebaseUid(String firebaseUid) {
        return moverRepository.findByFirebaseUid(firebaseUid)
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Mover not found for firebase uid: " + firebaseUid));
    }
    @Transactional
    public MoverResponse create(MoverRequest request) {
        if (moverRepository.existsByEmail(request.getEmail())) {
            throw new BadRequestException("Email already in use: " + request.getEmail());
        }
        Set<MovingService> services = resolveServices(request.getServiceIds());
        Mover mover = Mover.builder()
                .name(request.getName())
                .companyName(request.getCompanyName())
                .email(request.getEmail())
                .phoneNumber(request.getPhoneNumber())
                .address(request.getAddress())
                .description(request.getDescription())
                .avatarUrl(request.getAvatarUrl())
                .vehicleUrl(request.getVehicleUrl())
                .services(services)
                .build();
        boolean acceptsLongDistance = Boolean.TRUE.equals(request.getAcceptsLongDistance());
        mover.setServiceAreas(buildServiceAreas(mover, request.getSubAreaIds(), acceptsLongDistance));
        mover.setProfileCompleted(isProfileComplete(mover.getServiceAreas(), services));
        return toResponse(moverRepository.save(mover));
    }
    @Transactional
    public MoverResponse register(MoverRegisterRequest request) {
        if (moverRepository.existsByEmail(request.getEmail())) {
            throw new BadRequestException("Email already registered: " + request.getEmail());
        }
        if (moverRepository.existsByFirebaseUid(request.getFirebaseUid())) {
            throw new BadRequestException("Firebase UID already registered: " + request.getFirebaseUid());
        }
        Set<MovingService> services = resolveServices(request.getServiceIds());
        Mover mover = Mover.builder()
                .firebaseUid(request.getFirebaseUid())
                .name(request.getName())
                .companyName(request.getCompanyName())
                .email(request.getEmail())
                .phoneNumber(request.getPhoneNumber())
                .address(request.getAddress())
                .description(request.getDescription())
                .avatarUrl(request.getAvatarUrl())
                .vehicleUrl(request.getVehicleUrl())
                .services(services)
                .build();
        boolean acceptsLongDistance = Boolean.TRUE.equals(request.getAcceptsLongDistance());
        mover.setServiceAreas(buildServiceAreas(mover, request.getSubAreaIds(), acceptsLongDistance));
        mover.setProfileCompleted(isProfileComplete(mover.getServiceAreas(), services));
        return toResponse(moverRepository.save(mover));
    }

    @Transactional
    public MoverResponse update(UUID id, MoverRequest request) {
        Mover mover = getOrThrow(id);
        mover.setName(request.getName());
        mover.setCompanyName(request.getCompanyName());
        mover.setEmail(request.getEmail());
        mover.setPhoneNumber(request.getPhoneNumber());
        mover.setAddress(request.getAddress());
        mover.setDescription(request.getDescription());
        mover.setAvatarUrl(request.getAvatarUrl());
        mover.setVehicleUrl(request.getVehicleUrl());
        // null = leave unchanged; [] = clear. Current ids are exposed via
        // MoverResponse.serviceAreaIds/serviceIds for clients to prefill.
        // acceptsLongDistance: null means "keep whatever it currently is" so a
        // client that only edits unrelated fields doesn't silently reset it.
        if (request.getSubAreaIds() != null || request.getAcceptsLongDistance() != null) {
            boolean acceptsLongDistance = request.getAcceptsLongDistance() != null
                    ? request.getAcceptsLongDistance()
                    : currentAcceptsLongDistance(mover);
            Set<Long> subAreaIds = request.getSubAreaIds() != null
                    ? request.getSubAreaIds()
                    : mover.getServiceAreas().stream().map(msa -> msa.getSubArea().getId()).collect(Collectors.toSet());
            updateServiceAreas(mover, subAreaIds, acceptsLongDistance);
        }
        if (request.getServiceIds() != null) {
            mover.setServices(resolveServices(request.getServiceIds()));
        }
        mover.setProfileCompleted(isProfileComplete(mover.getServiceAreas(), mover.getServices()));
        return toResponse(moverRepository.save(mover));
    }
    public void delete(UUID id) {
        moverRepository.delete(getOrThrow(id));
    }
    private Mover getOrThrow(UUID id) {
        return moverRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Mover not found: " + id));
    }
    // Diffs in place rather than clear()+addAll(): with orphanRemoval=true,
    // removing and re-adding a row with the same composite id in one flush
    // confuses Hibernate ("deleted object would be re-saved by cascade"), so
    // surviving sub areas are mutated and only genuinely new/removed ids
    // touch the collection's membership.
    private void updateServiceAreas(Mover mover, Set<Long> targetSubAreaIds, boolean acceptsLongDistance) {
        Set<MoverServiceArea> current = mover.getServiceAreas();
        current.removeIf(msa -> !targetSubAreaIds.contains(msa.getSubArea().getId()));
        current.forEach(msa -> msa.setAcceptsLongDistance(acceptsLongDistance));

        Set<Long> existingIds = current.stream().map(msa -> msa.getSubArea().getId()).collect(Collectors.toSet());
        Set<Long> idsToAdd = targetSubAreaIds.stream()
                .filter(subAreaId -> !existingIds.contains(subAreaId))
                .collect(Collectors.toSet());
        current.addAll(buildServiceAreas(mover, idsToAdd, acceptsLongDistance));
    }
    private Set<MoverServiceArea> buildServiceAreas(Mover mover, Set<Long> subAreaIds, boolean acceptsLongDistance) {
        if (subAreaIds == null || subAreaIds.isEmpty()) return new HashSet<>();
        Set<SubArea> subAreas = new HashSet<>(subAreaRepository.findAllById(subAreaIds));
        return subAreas.stream()
                .map(subArea -> MoverServiceArea.builder()
                        .mover(mover)
                        .subArea(subArea)
                        .acceptsLongDistance(acceptsLongDistance)
                        .build())
                .collect(Collectors.toSet());
    }
    private boolean currentAcceptsLongDistance(Mover mover) {
        return mover.getServiceAreas().stream().findAny().map(MoverServiceArea::isAcceptsLongDistance).orElse(false);
    }
    private Set<MovingService> resolveServices(Set<Long> ids) {
        if (ids == null || ids.isEmpty()) return new HashSet<>();
        return new HashSet<>(movingServiceRepository.findAllById(ids));
    }
    private boolean isProfileComplete(Set<MoverServiceArea> serviceAreas, Set<MovingService> services) {
        return !serviceAreas.isEmpty() && !services.isEmpty();
    }
    private MoverResponse toResponse(Mover mover) {
        return MoverResponse.builder()
                .id(mover.getId())
                .name(mover.getName())
                .companyName(mover.getCompanyName())
                .email(mover.getEmail())
                .phoneNumber(mover.getPhoneNumber())
                .address(mover.getAddress())
                .description(mover.getDescription())
                .avatarUrl(mover.getAvatarUrl())
                .vehicleUrl(mover.getVehicleUrl())
                .serviceAreas(mover.getServiceAreas().stream()
                        .map(msa -> msa.getSubArea().getName())
                        .collect(Collectors.toSet()))
                .services(mover.getServices().stream()
                        .map(MovingService::getName)
                        .collect(Collectors.toSet()))
                .serviceAreaIds(mover.getServiceAreas().stream()
                        .map(msa -> msa.getSubArea().getId())
                        .collect(Collectors.toSet()))
                .serviceIds(mover.getServices().stream().map(MovingService::getId).collect(Collectors.toSet()))
                .acceptsLongDistance(currentAcceptsLongDistance(mover))
                .profileCompleted(mover.isProfileCompleted())
                .createdAt(mover.getCreatedAt())
                .averageRating(mover.getAverageRating())
                .reviewCount(mover.getReviewCount())
                .build();
    }
}
