package com.lycheetech.movingapi.rfq;

import com.lycheetech.movingapi.address.ParkingType;
import com.lycheetech.movingapi.common.exception.BadRequestException;
import com.lycheetech.movingapi.common.exception.ResourceNotFoundException;
import com.lycheetech.movingapi.common.geo.GeoDistanceUtil;
import com.lycheetech.movingapi.lookup.additionalservice.AdditionalService;
import com.lycheetech.movingapi.lookup.additionalservice.AdditionalServiceRepository;
import com.lycheetech.movingapi.lookup.additionalservice.AdditionalServiceService;
import com.lycheetech.movingapi.lookup.geo.GeographyResolutionService;
import com.lycheetech.movingapi.lookup.geo.GeographyService;
import com.lycheetech.movingapi.lookup.geo.MetroArea;
import com.lycheetech.movingapi.lookup.movingservice.MovingService;
import com.lycheetech.movingapi.lookup.movingservice.MovingServiceRepository;
import com.lycheetech.movingapi.lookup.movingservice.MovingServiceService;
import com.lycheetech.movingapi.lookup.propertytype.PropertyType;
import com.lycheetech.movingapi.lookup.propertytype.PropertyTypeRepository;
import com.lycheetech.movingapi.lookup.propertytype.dto.PropertyTypeResponse;
import com.lycheetech.movingapi.media.MediaService;
import com.lycheetech.movingapi.notification.event.NotificationEventType;
import com.lycheetech.movingapi.notification.event.RfqNotificationEvent;
import com.lycheetech.movingapi.rfq.dto.RfqAddress;
import com.lycheetech.movingapi.rfq.dto.RfqAdditionalServiceResponse;
import com.lycheetech.movingapi.rfq.dto.RfqLookupsResponse;
import com.lycheetech.movingapi.rfq.dto.RfqPhotoRequest;
import com.lycheetech.movingapi.rfq.dto.RfqPhotoResponse;
import com.lycheetech.movingapi.rfq.dto.RfqRequest;
import com.lycheetech.movingapi.rfq.dto.RfqResponse;
import com.lycheetech.movingapi.user.UserRepository;
import io.awspring.cloud.sqs.operations.SqsTemplate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class RfqService {

    private final RfqRepository rfqRepository;
    private final RfqPhotoRepository rfqPhotoRepository;
    private final RfqStatusRepository rfqStatusRepository;
    private final UserRepository userRepository;
    private final MovingServiceRepository movingServiceRepository;
    private final PropertyTypeRepository propertyTypeRepository;
    private final GeoDistanceUtil geoDistanceUtil;
    private final GeographyResolutionService geographyResolutionService;
    private final GeographyService geographyService;
    private final MovingServiceService movingServiceService;
    private final AdditionalServiceRepository additionalServiceRepository;
    private final AdditionalServiceService additionalServiceService;
    private final MediaService mediaService;
    private final SqsTemplate sqsTemplate;

    @Value("${app.sqs.notification-queue}")
    private String notificationQueue;

    public List<RfqResponse> findAll() {
        return rfqRepository.findAll().stream().map(this::toResponse).toList();
    }

    public List<RfqResponse> findByUser(UUID userId) {
        return rfqRepository.findByUserId(userId).stream().map(this::toResponse).toList();
    }

    public List<RfqResponse> findOpenByUser(UUID userId) {
        return rfqRepository.findByUserIdAndStatusName(userId, "OPEN").stream().map(this::toResponse).toList();
    }

    // Marketplace feed for movers: every RFQ still accepting bids, newest first.
    public List<RfqResponse> findOpen() {
        return rfqRepository.findByStatusName("OPEN").stream()
                .sorted(Comparator.comparing(Rfq::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::toResponse)
                .toList();
    }

    public RfqResponse findById(UUID id) {
        return toResponse(getOrThrow(id));
    }

    // Invoked by RfqExpirationScheduler. Bulk-flips every OPEN RFQ whose move
    // date has already fully passed to EXPIRED, so stale requests stop
    // showing up in the mover marketplace feed and the customer's "open RFQs"
    // list without requiring anyone to act on them. The cutoff is "today"
    // (not "tomorrow"), so an RFQ stays OPEN through its actual move date and
    // only expires the day after - returns the number of RFQs expired.
    @Transactional
    public int expirePastMoveDateRfqs() {
        var openStatus = rfqStatusRepository.findByName("OPEN")
                .orElseThrow(() -> new ResourceNotFoundException("RFQ status not found: OPEN"));
        var expiredStatus = rfqStatusRepository.findByName("EXPIRED")
                .orElseThrow(() -> new ResourceNotFoundException("RFQ status not found: EXPIRED"));
        return rfqRepository.expireOpenRfqsWithMoveDateBefore(openStatus, expiredStatus, LocalDate.now());
    }

    // Reference data to bootstrap the "create RFQ" wizard in one round trip
    // (see RfqLookupsResponse for why sub-areas is excluded).
    public RfqLookupsResponse getLookups() {
        return RfqLookupsResponse.builder()
                .movingServices(movingServiceService.findAll())
                .parkingTypes(List.of(ParkingType.values()))
                .propertyTypes(propertyTypeRepository.findAllByIsActiveTrueOrderByDisplayOrderAsc().stream()
                        .map(this::toPropertyTypeResponse)
                        .toList())
                .geography(geographyService.findAll())
                .additionalServices(additionalServiceService.findAllForLookup())
                .build();
    }

    @Transactional
    public RfqResponse create(String cognitoSub, RfqRequest request) {
        var user = userRepository.findByCognitoSub(cognitoSub)
                .orElseThrow(() -> new ResourceNotFoundException("User not found for Cognito sub: " + cognitoSub));
        // A brand-new RFQ is always OPEN - status is system-controlled, not
        // client-supplied, so request.getStatusId() is ignored on create.
        var status = rfqStatusRepository.findByName("OPEN")
                .orElseThrow(() -> new ResourceNotFoundException("RFQ status not found: OPEN"));
        var service = resolveService(request.getServiceId());
        PropertyType originPropertyType = resolveAndApplyPropertyType(request.getOriginAddress());
        resolveAndApplyPropertyType(request.getDestinationAddress());

        Rfq.RfqBuilder rfqBuilder = Rfq.builder()
                .user(user)
                .service(service)
                .status(status)
                .originAddress(request.getOriginAddress())
                .destinationAddress(request.getDestinationAddress())
                .moveDate(request.getMoveDate())
                .timeWindow(request.getTimeWindow())
                .roomsToMove(request.getRoomsToMove())
                .estimatedCubicFeet(calculateEstimatedCubicFeet(service, originPropertyType, request.getRoomsToMove()))
                .isFlexibleDate(request.isFlexibleDate())
                .notes(request.getNotes())
                .estimatedDistanceKm(estimateDistanceKm(request.getOriginAddress(), request.getDestinationAddress()))
                .originMetroArea(resolveOriginMetroArea(request.getOriginAddress()));
        if (request.getSpecialtyItems() != null) {
            rfqBuilder.specialtyItems(request.getSpecialtyItems());
        }
        if (request.getAdditionalServices() != null) {
            rfqBuilder.additionalServices(resolveAdditionalServices(request.getAdditionalServices(), service.getId()));
        }
        Rfq rfq = rfqBuilder.build();

        // Stitch-at-the-End: the wizard already uploaded each photo straight to
        // S3 via presigned URLs (see MediaController); here we just attach the
        // resulting keys to the brand-new RFQ, in the order the client sent
        // them, so the RFQ and its photos commit as a single transaction.
        stitchPhotos(rfq, request.getS3ObjectKeys());

        Rfq savedRfq = rfqRepository.save(rfq);
        publishRfqCreatedEventAfterCommit(savedRfq);

        return toResponse(savedRfq);
    }

    @Transactional
    public RfqResponse update(UUID id, RfqRequest request) {
        Rfq rfq = getOrThrow(id);
        // Status transitions (OPEN -> CLOSED/CANCELLED) are optional here;
        // only change it if the caller explicitly sent a statusId.
        if (request.getStatusId() != null) {
            var status = rfqStatusRepository.findById(request.getStatusId())
                    .orElseThrow(() -> new ResourceNotFoundException("RFQ status not found: " + request.getStatusId()));
            rfq.setStatus(status);
        }
        var service = resolveService(request.getServiceId());
        rfq.setService(service);
        PropertyType originPropertyType = resolveAndApplyPropertyType(request.getOriginAddress());
        resolveAndApplyPropertyType(request.getDestinationAddress());
        rfq.setOriginAddress(request.getOriginAddress());
        rfq.setDestinationAddress(request.getDestinationAddress());
        rfq.setMoveDate(request.getMoveDate());
        rfq.setTimeWindow(request.getTimeWindow());
        rfq.setRoomsToMove(request.getRoomsToMove());
        rfq.setEstimatedCubicFeet(calculateEstimatedCubicFeet(service, originPropertyType, request.getRoomsToMove()));
        rfq.setFlexibleDate(request.isFlexibleDate());
        rfq.setNotes(request.getNotes());
        rfq.setEstimatedDistanceKm(estimateDistanceKm(request.getOriginAddress(), request.getDestinationAddress()));
        rfq.setOriginMetroArea(resolveOriginMetroArea(request.getOriginAddress()));
        if (request.getSpecialtyItems() != null) {
            rfq.setSpecialtyItems(request.getSpecialtyItems());
        }
        if (request.getAdditionalServices() != null) {
            rfq.setAdditionalServices(resolveAdditionalServices(request.getAdditionalServices(), service.getId()));
        }
        Rfq savedRfq = rfqRepository.save(rfq);

        return toResponse(savedRfq);
    }

    public void delete(UUID id) {
        rfqRepository.delete(getOrThrow(id));
    }

    @Transactional
    public RfqPhotoResponse addPhoto(UUID rfqId, RfqPhotoRequest request) {
        Rfq rfq = getOrThrow(rfqId);
        RfqPhoto photo = toPhotoEntity(rfq, request);
        return toPhotoResponse(rfqPhotoRepository.save(photo));
    }

    @Transactional
    public List<RfqPhotoResponse> addPhotos(UUID rfqId, List<RfqPhotoRequest> requests) {
        Rfq rfq = getOrThrow(rfqId);
        List<RfqPhoto> photos = requests.stream().map(request -> toPhotoEntity(rfq, request)).toList();
        return rfqPhotoRepository.saveAll(photos).stream().map(this::toPhotoResponse).toList();
    }

    public List<RfqPhotoResponse> findPhotosByRfq(UUID rfqId) {
        return rfqPhotoRepository.findByRfqIdOrderByDisplayOrderAsc(rfqId).stream()
                .map(this::toPhotoResponse)
                .toList();
    }

    @Transactional
    public void deletePhoto(UUID rfqId, UUID photoId) {
        rfqPhotoRepository.deleteByIdAndRfqId(photoId, rfqId);
    }

    private Rfq getOrThrow(UUID id) {
        return rfqRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ not found: " + id));
    }

    // serviceId is required on the request (see RfqRequest.serviceId); fail
    // loudly on an unknown id rather than silently persisting a null
    // service_id, which previously masked stale/invalid ids from the client.
    private MovingService resolveService(Long serviceId) {
        return movingServiceRepository.findById(serviceId)
                .orElseThrow(() -> new ResourceNotFoundException("Moving service not found: " + serviceId));
    }

    // Resolves and validates the client-supplied additional-service codes in
    // two queries total (no N+1 regardless of how many codes are passed):
    // 1) confirms every code exists and is active, 2) confirms every
    // resolved service is actually mapped to this RFQ's moving service in
    // moving_service_additional_services. Dedupes the incoming codes first
    // since the client may send repeats.
    private Set<AdditionalService> resolveAdditionalServices(List<String> codes, Long movingServiceId) {
        if (codes == null || codes.isEmpty()) {
            return new LinkedHashSet<>();
        }
        Set<String> distinctCodes = new LinkedHashSet<>(codes);

        List<AdditionalService> resolved = additionalServiceRepository.findByCodeInAndIsActiveTrue(distinctCodes);
        if (resolved.size() != distinctCodes.size()) {
            Set<String> foundCodes = resolved.stream().map(AdditionalService::getCode)
                    .collect(Collectors.toSet());
            Set<String> unknown = distinctCodes.stream().filter(code -> !foundCodes.contains(code))
                    .collect(Collectors.toSet());
            throw new BadRequestException("Unknown or inactive additional service code(s): " + unknown);
        }

        Set<String> applicableCodes = additionalServiceRepository.findApplicableCodes(movingServiceId, distinctCodes);
        Set<String> inapplicable = distinctCodes.stream().filter(code -> !applicableCodes.contains(code))
                .collect(Collectors.toSet());
        if (!inapplicable.isEmpty()) {
            throw new BadRequestException(
                    "Additional service(s) not applicable to the selected moving service: " + inapplicable);
        }

        return new LinkedHashSet<>(resolved);
    }

    private BigDecimal estimateDistanceKm(RfqAddress origin, RfqAddress destination) {
        if (origin == null || destination == null) {
            return null;
        }
        return geoDistanceUtil.getDistanceKm(
                origin.getLatitude(), origin.getLongitude(),
                destination.getLatitude(), destination.getLongitude()
        ).orElse(null);
    }

    // Resolved once per create/update so mover matching never needs to parse
    // addresses at query time; null (never blocks RFQ creation) if the
    // origin's city has no known metro area alias - see
    // GeographyResolutionService.
    private MetroArea resolveOriginMetroArea(RfqAddress origin) {
        return geographyResolutionService.resolveMetroArea(origin).orElse(null);
    }

    // Resolves address.propertyType against the active property_types
    // catalog, populates propertyDisplayName from the match, and enforces
    // the per-stop elevator question: required (non-null) when the matched
    // type asks about elevators (e.g. 'apartment'), otherwise forced to
    // false regardless of what the client sent. Returns the resolved
    // PropertyType so callers (e.g. the cubic-feet calculation) can reuse
    // it without a second lookup.
    private PropertyType resolveAndApplyPropertyType(RfqAddress address) {
        if (address == null) {
            return null;
        }
        PropertyType propertyType = propertyTypeRepository.findBySlugAndIsActiveTrue(address.getPropertyType())
                .orElseThrow(() -> new BadRequestException("Unknown property type: " + address.getPropertyType()));
        address.setPropertyDisplayName(propertyType.getDisplayName());
        if (propertyType.isAskElevator()) {
            if (address.getHasElevator() == null) {
                throw new BadRequestException(
                        "hasElevator is required for property type: " + propertyType.getSlug());
            }
        } else {
            address.setHasElevator(false);
        }
        return propertyType;
    }

    // Backend-only truck/crew sizing estimate - never accept this from the
    // client. SMALL_MOVING uses fixed sizes keyed off a small roomsToMove
    // range (few items vs. a single room); RESIDENTIAL_MOVING (and any other
    // service, as a reasonable default) scales the origin property type's
    // base size by roomsToMove.
    private int calculateEstimatedCubicFeet(MovingService service, PropertyType originPropertyType, Integer roomsToMove) {
        int rooms = roomsToMove != null ? roomsToMove : 0;
        String code = service != null ? service.getCode() : null;
        if ("SMALL_MOVING".equals(code)) {
            if (rooms == 0) {
                return 150;
            }
            if (rooms == 1) {
                return 300;
            }
            throw new BadRequestException("roomsToMove must be 0 or 1 for SMALL_MOVING, got: " + rooms);
        }
        int baseCubicFeet = originPropertyType != null ? originPropertyType.getBaseCubicFeet() : 0;
        return baseCubicFeet + rooms * 300;
    }

    // Defers publishing until the surrounding transaction actually commits,
    // so a rolled-back RFQ creation never fans out a notification for data
    // that was never persisted. Falls back to publishing immediately if
    // called outside a transaction (e.g. from a test).
    private void publishRfqCreatedEventAfterCommit(Rfq rfq) {
        if (rfq.getOriginMetroArea() == null) {
            log.warn("RFQ {} has no resolved origin metro area; skipping mover push notification", rfq.getId());
            return;
        }

        RfqNotificationEvent event = new RfqNotificationEvent(
                NotificationEventType.RFQ_CREATED,
                rfq.getId(),
                rfq.getOriginMetroArea().getId(),
                rfq.getOriginMetroArea().getName(),
                rfq.getMoveDate(),
                Instant.now());

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    sendNotificationEvent(event);
                }
            });
        } else {
            sendNotificationEvent(event);
        }
    }

    // Fails soft: a dropped notification should never surface as an error
    // to the RFQ-creation caller.
    private void sendNotificationEvent(RfqNotificationEvent event) {
        try {
            sqsTemplate.send(notificationQueue, event);
        } catch (Exception ex) {
            log.warn("Failed to publish {} event for RFQ {}: {}", event.type(), event.rfqId(), ex.getMessage());
        }
    }

    private RfqResponse toResponse(Rfq rfq) {
        return RfqResponse.builder()
                .id(rfq.getId())
                .userId(rfq.getUser().getId())
                .userName(rfq.getUser().getFirstName() + " " + rfq.getUser().getLastName())
                .serviceId(rfq.getService() != null ? rfq.getService().getId() : null)
                .serviceName(rfq.getService() != null ? rfq.getService().getName() : null)
                .status(rfq.getStatus().getName())
                .originAddress(rfq.getOriginAddress())
                .destinationAddress(rfq.getDestinationAddress())
                .originMetroAreaId(rfq.getOriginMetroArea() != null ? rfq.getOriginMetroArea().getId() : null)
                .originMetroAreaName(rfq.getOriginMetroArea() != null ? rfq.getOriginMetroArea().getName() : null)
                .moveDate(rfq.getMoveDate())
                .timeWindow(rfq.getTimeWindow())
                .roomsToMove(rfq.getRoomsToMove())
                .estimatedCubicFeet(rfq.getEstimatedCubicFeet())
                .isFlexibleDate(rfq.isFlexibleDate())
                .notes(rfq.getNotes())
                .specialtyItems(rfq.getSpecialtyItems())
                .additionalServices(toAdditionalServiceResponses(rfq.getAdditionalServices()))
                .estimatedDistanceKm(rfq.getEstimatedDistanceKm())
                .photos(findPhotosByRfq(rfq.getId()))
                .createdAt(rfq.getCreatedAt())
                .build();
    }

    private List<RfqAdditionalServiceResponse> toAdditionalServiceResponses(Set<AdditionalService> additionalServices) {
        return additionalServices.stream()
                .map(service -> RfqAdditionalServiceResponse.builder()
                        .code(service.getCode())
                        .label(service.getLabel())
                        .build())
                .toList();
    }

    private RfqPhoto toPhotoEntity(Rfq rfq, RfqPhotoRequest request) {
        return RfqPhoto.builder()
                .rfq(rfq)
                .s3ObjectKey(request.getS3ObjectKey())
                .displayOrder(request.getDisplayOrder() != null ? request.getDisplayOrder() : 0)
                .build();
    }

    // Builds one RfqPhoto per key, with displayOrder fixed to its index so the
    // wizard's client-chosen ordering survives the round trip.
    private void stitchPhotos(Rfq rfq, List<String> s3ObjectKeys) {
        if (s3ObjectKeys == null || s3ObjectKeys.isEmpty()) {
            return;
        }
        for (int i = 0; i < s3ObjectKeys.size(); i++) {
            RfqPhoto photo = RfqPhoto.builder()
                    .s3ObjectKey(s3ObjectKeys.get(i))
                    .displayOrder((short) i)
                    .build();
            rfq.addPhoto(photo);
        }
    }

    private RfqPhotoResponse toPhotoResponse(RfqPhoto photo) {
        return RfqPhotoResponse.builder()
                .id(photo.getId())
                .s3ObjectKey(photo.getS3ObjectKey())
                .url(mediaService.generatePresignedGetUrl(photo.getS3ObjectKey()))
                .displayOrder(photo.getDisplayOrder())
                .build();
    }

    private PropertyTypeResponse toPropertyTypeResponse(PropertyType propertyType) {
        return PropertyTypeResponse.builder()
                .id(propertyType.getId())
                .slug(propertyType.getSlug())
                .displayName(propertyType.getDisplayName())
                .baseCubicFeet(propertyType.getBaseCubicFeet())
                .askElevator(propertyType.isAskElevator())
                .displayOrder(propertyType.getDisplayOrder())
                .isActive(propertyType.isActive())
                .build();
    }
}



