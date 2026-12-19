package com.lycheetech.movingapi.bid;

import com.lycheetech.movingapi.bid.dto.BidLineItemRequest;
import com.lycheetech.movingapi.bid.dto.BidLineItemResponse;
import com.lycheetech.movingapi.bid.dto.BidLookupsResponse;
import com.lycheetech.movingapi.bid.dto.BidRequest;
import com.lycheetech.movingapi.bid.dto.BidResponse;
import com.lycheetech.movingapi.bid.dto.BidTruckRequest;
import com.lycheetech.movingapi.bid.dto.BidTruckResponse;
import com.lycheetech.movingapi.bid.dto.CategoryUnitRuleResponse;
import com.lycheetech.movingapi.bid.dto.TruckTypeResponse;
import com.lycheetech.movingapi.common.exception.BadRequestException;
import com.lycheetech.movingapi.common.exception.ResourceNotFoundException;
import com.lycheetech.movingapi.mover.Mover;
import com.lycheetech.movingapi.mover.MoverRepository;
import com.lycheetech.movingapi.notification.NotificationPublisher;
import com.lycheetech.movingapi.notification.NotificationType;
import com.lycheetech.movingapi.notification.RecipientRole;
import com.lycheetech.movingapi.notification.event.NotificationEvent;
import com.lycheetech.movingapi.rfq.RfqRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BidService {

    private final BidRepository bidRepository;
    private final BidStatusRepository bidStatusRepository;
    private final MoverRepository moverRepository;
    private final RfqRepository rfqRepository;
    private final TruckTypeRepository truckTypeRepository;
    private final CategoryUnitRuleRepository categoryUnitRuleRepository;
    private final NotificationPublisher notificationPublisher;

    public List<BidResponse> findAll() {
        return bidRepository.findAll().stream().map(this::toResponse).toList();
    }

    public List<BidResponse> findByRfq(UUID rfqId) {
        return bidRepository.findByRfqId(rfqId).stream().map(this::toResponse).toList();
    }

    public List<BidResponse> findByMover(UUID moverId) {
        return bidRepository.findByMoverId(moverId).stream().map(this::toResponse).toList();
    }

    public BidResponse findById(UUID id) {
        return toResponse(getOrThrow(id));
    }

    // Reference data for the "place a bid" form: truck types, charge
    // category/unit enums, and the valid category/unit combinations.
    public BidLookupsResponse getLookups() {
        List<TruckTypeResponse> truckTypes = truckTypeRepository.findAll().stream()
                .filter(TruckType::getIsActive)
                .sorted(Comparator.comparing(TruckType::getSortOrder))
                .map(this::toTruckTypeResponse)
                .toList();

        List<CategoryUnitRuleResponse> categoryUnitRules = categoryUnitRuleRepository.findAll().stream()
                .sorted(Comparator.comparing(CategoryUnitRule::getSortOrder))
                .map(this::toCategoryUnitRuleResponse)
                .toList();

        return BidLookupsResponse.builder()
                .pricingTypes(List.of(PricingType.values()))
                .truckTypes(truckTypes)
                .categoryUnitRules(categoryUnitRules)
                .build();
    }

    @Transactional
    public BidResponse create(BidRequest request) {
        var mover = moverRepository.findById(request.getMoverId())
                .orElseThrow(() -> new ResourceNotFoundException("Mover not found: " + request.getMoverId()));
        var rfq = rfqRepository.findById(request.getRfqId())
                .orElseThrow(() -> new ResourceNotFoundException("RFQ not found: " + request.getRfqId()));
        if (!"OPEN".equals(rfq.getStatus().getName())) {
            throw new BadRequestException("This request is no longer accepting bids");
        }
        var status = request.getStatusId() != null
                ? bidStatusRepository.findById(request.getStatusId())
                    .orElseThrow(() -> new ResourceNotFoundException("Bid status not found: " + request.getStatusId()))
                : bidStatusRepository.findByName("PENDING")
                    .orElseThrow(() -> new ResourceNotFoundException("Bid status not found: PENDING"));

        Integer minHours = normalizeMinHours(request.getPricingType(), request.getMinHours());

        Bid bid = Bid.builder()
                .mover(mover)
                .rfq(rfq)
                .status(status)
                .pricingType(request.getPricingType())
                .basePriceCents(request.getBasePriceCents())
                .minHours(minHours)
                .crewSize(request.getCrewSize())
                .details(request.getDetails())
                .build();
        bid.getTrucks().addAll(buildTrucks(bid, request.getTrucks()));
        bid.getLineItems().addAll(buildLineItems(bid, request.getLineItems()));

        Bid saved = bidRepository.save(bid);
        notifyBidReceived(saved);
        return toResponse(saved);
    }

    @Transactional
    public BidResponse update(UUID id, BidRequest request) {
        Bid bid = getOrThrow(id);
        String previousStatus = bid.getStatus().getName();
        if (request.getStatusId() != null) {
            var status = bidStatusRepository.findById(request.getStatusId())
                    .orElseThrow(() -> new ResourceNotFoundException("Bid status not found: " + request.getStatusId()));
            bid.setStatus(status);
        }

        Integer minHours = normalizeMinHours(request.getPricingType(), request.getMinHours());

        bid.setPricingType(request.getPricingType());
        bid.setBasePriceCents(request.getBasePriceCents());
        bid.setMinHours(minHours);
        bid.setCrewSize(request.getCrewSize());
        bid.setDetails(request.getDetails());

        // Replace the full truck/line-item lists; orphanRemoval on Bid's
        // collections deletes the rows no longer referenced on flush.
        bid.getTrucks().clear();
        bid.getTrucks().addAll(buildTrucks(bid, request.getTrucks()));
        bid.getLineItems().clear();
        bid.getLineItems().addAll(buildLineItems(bid, request.getLineItems()));

        Bid saved = bidRepository.save(bid);
        notifyIfDecided(saved, previousStatus);
        if ("ACCEPTED".equals(saved.getStatus().getName()) && !"ACCEPTED".equals(previousStatus)) {
            rejectOtherBids(saved);
        }
        return toResponse(saved);
    }

    public void delete(UUID id) {
        bidRepository.delete(getOrThrow(id));
    }

    private Bid getOrThrow(UUID id) {
        return bidRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Bid not found: " + id));
    }

    // Mirrors the DB's check_hourly_minimum constraint at the application
    // layer so clients get a clean 400 instead of a raw constraint-violation
    // error, and so FIXED bids always get minHours normalized to 0.
    private Integer normalizeMinHours(PricingType pricingType, Integer minHours) {
        if (pricingType == PricingType.FIXED) {
            if (minHours != null && minHours != 0) {
                throw new BadRequestException("minHours must be 0 (or omitted) when pricingType is FIXED");
            }
            return 0;
        }
        // HOURLY: DB's check_hourly_minimum requires at least 1 hour.
        if (minHours == null || minHours < 1) {
            throw new BadRequestException("minHours must be at least 1 when pricingType is HOURLY");
        }
        return minHours;
    }

    private List<BidTruck> buildTrucks(Bid bid, List<BidTruckRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            return List.of();
        }
        List<BidTruck> trucks = new ArrayList<>();
        for (BidTruckRequest req : requests) {
            TruckType truckType = truckTypeRepository.findById(req.getTruckTypeCode())
                    .orElseThrow(() -> new BadRequestException("Unknown truck type: " + req.getTruckTypeCode()));
            trucks.add(BidTruck.builder()
                    .bid(bid)
                    .truckType(truckType)
                    .quantity(req.getQuantity() != null ? req.getQuantity() : 1)
                    .build());
        }
        return trucks;
    }

    private List<BidLineItem> buildLineItems(Bid bid, List<BidLineItemRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            return List.of();
        }
        List<BidLineItem> lineItems = new ArrayList<>();
        for (BidLineItemRequest req : requests) {
            // Mirrors the DB's fk_valid_category_unit constraint so clients
            // get a clean 400 instead of a raw constraint-violation error.
            categoryUnitRuleRepository.findByCategoryAndUnitType(req.getCategory(), req.getUnitType())
                    .orElseThrow(() -> new BadRequestException(
                            "Unit type " + req.getUnitType() + " is not valid for category " + req.getCategory()));
            lineItems.add(BidLineItem.builder()
                    .bid(bid)
                    .category(req.getCategory())
                    .label(req.getLabel())
                    .unitType(req.getUnitType())
                    .quantity(req.getQuantity() != null ? req.getQuantity() : BigDecimal.ONE)
                    .unitPriceCents(req.getUnitPriceCents())
                    .isConditional(Objects.requireNonNullElse(req.getIsConditional(), false))
                    .build());
        }
        return lineItems;
    }

    // Notifications are sent to SQS only after the surrounding transaction
    // commits (see NotificationPublisher).
    private void notifyBidReceived(Bid bid) {
        Mover mover = bid.getMover();
        String moverName = mover.getCompanyName() != null && !mover.getCompanyName().isBlank()
                ? mover.getCompanyName()
                : mover.getName();
        notificationPublisher.publish(NotificationEvent.of(
                NotificationType.BID_RECEIVED,
                bid.getRfq().getUser().getId(),
                RecipientRole.USER,
                "New bid on your move",
                moverName + " offered " + formatPrice(bid),
                bidData(bid)));
    }

    private void notifyIfDecided(Bid bid, String previousStatus) {
        String status = bid.getStatus().getName();
        if (status.equals(previousStatus)) {
            return;
        }
        String moveDate = String.valueOf(bid.getRfq().getMoveDate());
        NotificationEvent event = switch (status) {
            case "ACCEPTED" -> NotificationEvent.of(NotificationType.BID_ACCEPTED,
                    bid.getMover().getId(), RecipientRole.MOVER,
                    "Your bid was accepted",
                    "Your " + formatPrice(bid) + " bid for the move on " + moveDate + " was accepted.",
                    bidData(bid));
            case "REJECTED" -> NotificationEvent.of(NotificationType.BID_REJECTED,
                    bid.getMover().getId(), RecipientRole.MOVER,
                    "Bid not selected",
                    "Your bid for the move on " + moveDate + " was not selected.",
                    bidData(bid));
            default -> null;
        };
        if (event != null) {
            notificationPublisher.publish(event);
        }
    }

    // Only one bid can win an RFQ: once a bid is accepted, every other bid on
    // the same RFQ that hasn't already been decided (REJECTED) or pulled by
    // the mover (WITHDRAWN) is auto-rejected, each firing its own
    // BID_REJECTED notification via the existing notifyIfDecided path.
    private void rejectOtherBids(Bid acceptedBid) {
        var rejectedStatus = bidStatusRepository.findByName("REJECTED")
                .orElseThrow(() -> new ResourceNotFoundException("Bid status not found: REJECTED"));
        List<Bid> others = bidRepository.findByRfqIdAndIdNot(acceptedBid.getRfq().getId(), acceptedBid.getId());
        for (Bid other : others) {
            String previousStatus = other.getStatus().getName();
            if ("REJECTED".equals(previousStatus) || "WITHDRAWN".equals(previousStatus)) {
                continue;
            }
            other.setStatus(rejectedStatus);
            bidRepository.save(other);
            notifyIfDecided(other, previousStatus);
        }
    }

    private static String formatPrice(Bid bid) {
        String amount = "$" + centsToDollars(bid.getBasePriceCents());
        if (bid.getPricingType() == PricingType.HOURLY) {
            amount += "/hr";
            if (bid.getMinHours() != null && bid.getMinHours() > 0) {
                amount += " (min " + bid.getMinHours() + " hrs)";
            }
        }
        return amount;
    }

    private static String centsToDollars(Integer cents) {
        return BigDecimal.valueOf(cents, 2).toPlainString();
    }

    private static Map<String, String> bidData(Bid bid) {
        return Map.of(
                "bidId", bid.getId().toString(),
                "rfqId", bid.getRfq().getId().toString());
    }

    private BidResponse toResponse(Bid bid) {
        return BidResponse.builder()
                .id(bid.getId())
                .moverId(bid.getMover().getId())
                .moverName(bid.getMover().getName())
                .rfqId(bid.getRfq().getId())
                .status(bid.getStatus().getName())
                .pricingType(bid.getPricingType())
                .basePriceCents(bid.getBasePriceCents())
                .minHours(bid.getMinHours())
                .crewSize(bid.getCrewSize())
                .details(bid.getDetails())
                .trucks(bid.getTrucks().stream().map(this::toTruckResponse).toList())
                .lineItems(bid.getLineItems().stream().map(this::toLineItemResponse).toList())
                .createdAt(bid.getCreatedAt())
                .build();
    }

    private BidTruckResponse toTruckResponse(BidTruck bidTruck) {
        return BidTruckResponse.builder()
                .truckTypeCode(bidTruck.getTruckType().getCode())
                .truckTypeDisplayName(bidTruck.getTruckType().getDisplayName())
                .quantity(bidTruck.getQuantity())
                .build();
    }

    private TruckTypeResponse toTruckTypeResponse(TruckType truckType) {
        return TruckTypeResponse.builder()
                .code(truckType.getCode())
                .displayName(truckType.getDisplayName())
                .capacityCuft(truckType.getCapacityCuft())
                .recommendedFor(truckType.getRecommendedFor())
                .sortOrder(truckType.getSortOrder())
                .build();
    }

    private CategoryUnitRuleResponse toCategoryUnitRuleResponse(CategoryUnitRule rule) {
        return CategoryUnitRuleResponse.builder()
                .category(rule.getCategory())
                .unitType(rule.getUnitType())
                .isDefault(rule.getIsDefault())
                .allowConditional(rule.getAllowConditional())
                .sortOrder(rule.getSortOrder())
                .build();
    }

    private BidLineItemResponse toLineItemResponse(BidLineItem lineItem) {
        return BidLineItemResponse.builder()
                .id(lineItem.getId())
                .category(lineItem.getCategory())
                .label(lineItem.getLabel())
                .unitType(lineItem.getUnitType())
                .quantity(lineItem.getQuantity())
                .unitPriceCents(lineItem.getUnitPriceCents())
                .isConditional(lineItem.getIsConditional())
                .build();
    }
}
