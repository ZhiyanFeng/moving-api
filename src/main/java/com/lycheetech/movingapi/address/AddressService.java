package com.lycheetech.movingapi.address;

import com.lycheetech.movingapi.address.dto.AddressRequest;
import com.lycheetech.movingapi.address.dto.AddressResponse;
import com.lycheetech.movingapi.common.exception.ResourceNotFoundException;
import com.lycheetech.movingapi.rfq.dto.RfqAddress;
import com.lycheetech.movingapi.user.User;
import com.lycheetech.movingapi.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AddressService {

    private final AddressRepository addressRepository;
    private final UserRepository userRepository;

    public List<AddressResponse> findByUser(UUID userId) {
        return addressRepository.findByUserId(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    public AddressResponse findById(UUID id) {
        return toResponse(getOrThrow(id));
    }

    @Transactional
    public AddressResponse create(AddressRequest request) {
        User user = resolveUser(request.getUserId());

        Address address = Address.builder()
                .user(user)
                .googlePlaceId(request.getGooglePlaceId())
                .formattedAddress(request.getFormattedAddress())
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .postalCode(request.getPostalCode())
                .city(request.getCity())
                .stateProvince(request.getStateProvince())
                .country(request.getCountry())
                .label(request.getLabel())
                .unitApartmentNumber(request.getUnitApartmentNumber())
                .hasElevator(request.getHasElevator() != null && request.getHasElevator())
                .stairsFlights(request.getStairsFlights())
                .parkingType(request.getParkingType())
                .parkingNotes(request.getParkingNotes())
                .build();
        return toResponse(addressRepository.save(address));
    }

    @Transactional
    public AddressResponse update(UUID id, AddressRequest request) {
        Address address = getOrThrow(id);
        address.setUser(resolveUser(request.getUserId()));
        address.setGooglePlaceId(request.getGooglePlaceId());
        address.setFormattedAddress(request.getFormattedAddress());
        address.setLatitude(request.getLatitude());
        address.setLongitude(request.getLongitude());
        address.setPostalCode(request.getPostalCode());
        address.setCity(request.getCity());
        address.setStateProvince(request.getStateProvince());
        address.setCountry(request.getCountry());
        address.setLabel(request.getLabel());
        address.setUnitApartmentNumber(request.getUnitApartmentNumber());
        address.setHasElevator(request.getHasElevator() != null && request.getHasElevator());
        address.setStairsFlights(request.getStairsFlights());
        address.setParkingType(request.getParkingType());
        address.setParkingNotes(request.getParkingNotes());
        return toResponse(addressRepository.save(address));
    }

    @Transactional
    public void delete(UUID id) {
        addressRepository.delete(getOrThrow(id));
    }

    // Auto-saves (or reuses) an address-book entry from an RFQ's
    // origin/destination snapshot when a bid is accepted and a Move is
    // booked (see MoveService.create), so the customer never has to
    // manually re-enter an address they already typed in the RFQ wizard.
    // Reuses an existing row for the same user+place instead of creating a
    // duplicate every time the same address is booked, refreshing its
    // access details (elevator/stairs/parking) from the latest snapshot.
    @Transactional
    public Address saveFromRfq(RfqAddress rfqAddress, User user) {
        Address address = findReusableAddress(rfqAddress, user)
                .orElseGet(() -> Address.builder().user(user).build());

        address.setGooglePlaceId(rfqAddress.getPlaceId());
        address.setFormattedAddress(rfqAddress.getFormattedAddress());
        address.setLatitude(rfqAddress.getLatitude());
        address.setLongitude(rfqAddress.getLongitude());
        address.setPostalCode(rfqAddress.getPostalCode());
        address.setCity(rfqAddress.getCity());
        address.setStateProvince(rfqAddress.getStateProvince());
        address.setCountry(rfqAddress.getCountry());
        address.setUnitApartmentNumber(rfqAddress.getUnitApartmentNumber());
        address.setHasElevator(rfqAddress.getHasElevator() != null && rfqAddress.getHasElevator());
        address.setStairsFlights(rfqAddress.getStairsFlights());
        address.setParkingType(rfqAddress.getParkingType());
        address.setParkingNotes(rfqAddress.getParkingNotes());
        return addressRepository.save(address);
    }

    // No placeId (free-form address, no Google widget resolution) means
    // there is nothing reliable to dedupe on, so always create a new row.
    private Optional<Address> findReusableAddress(RfqAddress rfqAddress, User user) {
        if (user == null || rfqAddress.getPlaceId() == null) {
            return Optional.empty();
        }
        return addressRepository.findByUserIdAndGooglePlaceId(user.getId(), rfqAddress.getPlaceId()).stream()
                .filter(a -> Objects.equals(a.getUnitApartmentNumber(), rfqAddress.getUnitApartmentNumber()))
                .findFirst();
    }

    private User resolveUser(UUID userId) {
        if (userId == null) {
            return null;
        }
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
    }

    private Address getOrThrow(UUID id) {
        return addressRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Address not found: " + id));
    }

    private AddressResponse toResponse(Address a) {
        return AddressResponse.builder()
                .id(a.getId())
                .userId(a.getUser() != null ? a.getUser().getId() : null)
                .googlePlaceId(a.getGooglePlaceId())
                .formattedAddress(a.getFormattedAddress())
                .latitude(a.getLatitude())
                .longitude(a.getLongitude())
                .postalCode(a.getPostalCode())
                .city(a.getCity())
                .stateProvince(a.getStateProvince())
                .country(a.getCountry())
                .label(a.getLabel())
                .unitApartmentNumber(a.getUnitApartmentNumber())
                .hasElevator(a.getHasElevator())
                .stairsFlights(a.getStairsFlights())
                .parkingType(a.getParkingType())
                .parkingNotes(a.getParkingNotes())
                .createdAt(a.getCreatedAt())
                .updatedAt(a.getUpdatedAt())
                .build();
    }
}

