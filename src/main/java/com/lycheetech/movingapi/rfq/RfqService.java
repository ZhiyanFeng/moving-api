package com.lycheetech.movingapi.rfq;

import com.lycheetech.movingapi.common.exception.ResourceNotFoundException;
import com.lycheetech.movingapi.common.geo.GeoDistanceUtil;
import com.lycheetech.movingapi.lookup.movingservice.MovingServiceRepository;
import com.lycheetech.movingapi.rfq.dto.RfqAddress;
import com.lycheetech.movingapi.rfq.dto.RfqPhotoRequest;
import com.lycheetech.movingapi.rfq.dto.RfqPhotoResponse;
import com.lycheetech.movingapi.rfq.dto.RfqRequest;
import com.lycheetech.movingapi.rfq.dto.RfqResponse;
import com.lycheetech.movingapi.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RfqService {

    private final RfqRepository rfqRepository;
    private final RfqPhotoRepository rfqPhotoRepository;
    private final RfqStatusRepository rfqStatusRepository;
    private final UserRepository userRepository;
    private final MovingServiceRepository movingServiceRepository;
    private final GeoDistanceUtil geoDistanceUtil;

    public List<RfqResponse> findAll() {
        return rfqRepository.findAll().stream().map(this::toResponse).toList();
    }

    public List<RfqResponse> findByUser(UUID userId) {
        return rfqRepository.findByUserId(userId).stream().map(this::toResponse).toList();
    }

    public List<RfqResponse> findOpenByUser(UUID userId) {
        return rfqRepository.findByUserIdAndStatusName(userId, "OPEN").stream().map(this::toResponse).toList();
    }

    public RfqResponse findById(UUID id) {
        return toResponse(getOrThrow(id));
    }

    @Transactional
    public RfqResponse create(String firebaseUid, RfqRequest request) {
        var user = userRepository.findByFirebaseUid(firebaseUid)
                .orElseThrow(() -> new ResourceNotFoundException("User not found for firebase uid: " + firebaseUid));
        // A brand-new RFQ is always OPEN - status is system-controlled, not
        // client-supplied, so request.getStatusId() is ignored on create.
        var status = rfqStatusRepository.findByName("OPEN")
                .orElseThrow(() -> new ResourceNotFoundException("RFQ status not found: OPEN"));
        var service = request.getServiceId() != null
                ? movingServiceRepository.findById(request.getServiceId()).orElse(null)
                : null;

        Rfq.RfqBuilder rfqBuilder = Rfq.builder()
                .user(user)
                .service(service)
                .status(status)
                .originAddress(request.getOriginAddress())
                .destinationAddress(request.getDestinationAddress())
                .moveDate(request.getMoveDate())
                .isFlexibleDate(request.isFlexibleDate())
                .notes(request.getNotes())
                .estimatedDistanceKm(estimateDistanceKm(request.getOriginAddress(), request.getDestinationAddress()));
        if (request.getSpecialtyItems() != null) {
            rfqBuilder.specialtyItems(request.getSpecialtyItems());
        }
        if (request.getAdditionalServices() != null) {
            rfqBuilder.additionalServices(request.getAdditionalServices());
        }
        Rfq rfq = rfqBuilder.build();

        // Stitch-at-the-End: the wizard already uploaded each photo straight to
        // S3 via presigned URLs (see MediaController); here we just attach the
        // resulting keys to the brand-new RFQ, in the order the client sent
        // them, so the RFQ and its photos commit as a single transaction.
        stitchPhotos(rfq, request.getS3ObjectKeys());

        Rfq savedRfq = rfqRepository.save(rfq);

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
        var service = request.getServiceId() != null
                ? movingServiceRepository.findById(request.getServiceId()).orElse(null)
                : null;
        rfq.setService(service);
        rfq.setOriginAddress(request.getOriginAddress());
        rfq.setDestinationAddress(request.getDestinationAddress());
        rfq.setMoveDate(request.getMoveDate());
        rfq.setFlexibleDate(request.isFlexibleDate());
        rfq.setNotes(request.getNotes());
        rfq.setEstimatedDistanceKm(estimateDistanceKm(request.getOriginAddress(), request.getDestinationAddress()));
        if (request.getSpecialtyItems() != null) {
            rfq.setSpecialtyItems(request.getSpecialtyItems());
        }
        if (request.getAdditionalServices() != null) {
            rfq.setAdditionalServices(request.getAdditionalServices());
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

    private BigDecimal estimateDistanceKm(RfqAddress origin, RfqAddress destination) {
        if (origin == null || destination == null) {
            return null;
        }
        return geoDistanceUtil.getDistanceKm(
                origin.getLatitude(), origin.getLongitude(),
                destination.getLatitude(), destination.getLongitude()
        ).orElse(null);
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
                .moveDate(rfq.getMoveDate())
                .isFlexibleDate(rfq.isFlexibleDate())
                .notes(rfq.getNotes())
                .specialtyItems(rfq.getSpecialtyItems())
                .additionalServices(rfq.getAdditionalServices())
                .estimatedDistanceKm(rfq.getEstimatedDistanceKm())
                .photos(findPhotosByRfq(rfq.getId()))
                .createdAt(rfq.getCreatedAt())
                .build();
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
                .displayOrder(photo.getDisplayOrder())
                .build();
    }
}



