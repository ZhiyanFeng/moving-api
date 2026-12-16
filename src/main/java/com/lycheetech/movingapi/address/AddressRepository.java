package com.lycheetech.movingapi.address;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AddressRepository extends JpaRepository<Address, UUID> {

    List<Address> findByUserId(UUID userId);

    // Used to reuse an existing address-book entry when auto-saving an
    // RFQ's origin/destination snapshot at move-booking time (see
    // AddressService.saveFromRfq), instead of creating a duplicate row for
    // every move at the same place.
    List<Address> findByUserIdAndGooglePlaceId(UUID userId, String googlePlaceId);
}

