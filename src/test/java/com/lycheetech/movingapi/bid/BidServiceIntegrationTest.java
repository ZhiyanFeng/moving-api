package com.lycheetech.movingapi.bid;

import com.lycheetech.movingapi.bid.dto.BidRequest;
import com.lycheetech.movingapi.bid.dto.BidResponse;
import com.lycheetech.movingapi.mover.Mover;
import com.lycheetech.movingapi.mover.MoverRepository;
import com.lycheetech.movingapi.rfq.dto.RfqAddress;
import com.lycheetech.movingapi.rfq.dto.RfqRequest;
import com.lycheetech.movingapi.rfq.dto.RfqResponse;
import com.lycheetech.movingapi.rfq.RfqService;
import com.lycheetech.movingapi.rfq.TimeWindow;
import com.lycheetech.movingapi.user.User;
import com.lycheetech.movingapi.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies that accepting one bid auto-rejects every other bid on the same
 * RFQ (see BidService.rejectOtherBids), against the real Postgres instance
 * (Flyway-migrated).
 */
@SpringBootTest
@Transactional
class BidServiceIntegrationTest {

    @Autowired
    private BidService bidService;

    @Autowired
    private RfqService rfqService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private MoverRepository moverRepository;

    @Autowired
    private com.lycheetech.movingapi.lookup.movingservice.MovingServiceRepository movingServiceRepository;

    @Autowired
    private BidStatusRepository bidStatusRepository;

    @Test
    void acceptingOneBid_autoRejectsOtherOpenBidsOnTheSameRfq_butLeavesWithdrawnBidsAlone() {
        User user = userRepository.save(testUser());
        Mover mover1 = moverRepository.save(testMover());
        Mover mover2 = moverRepository.save(testMover());
        Mover mover3 = moverRepository.save(testMover());

        RfqResponse rfq = rfqService.create(user.getCognitoSub(), rfqRequest());

        BidResponse bid1 = bidService.create(bidRequest(mover1.getId(), rfq.getId()));
        BidResponse bid2 = bidService.create(bidRequest(mover2.getId(), rfq.getId()));
        BidResponse bid3 = bidService.create(bidRequest(mover3.getId(), rfq.getId()));

        // bid3 was withdrawn by its mover before any decision was made.
        BidRequest withdrawRequest = bidRequest(mover3.getId(), rfq.getId());
        withdrawRequest.setStatusId(bidStatusRepository.findByName("WITHDRAWN").orElseThrow().getId());
        bidService.update(bid3.getId(), withdrawRequest);

        // Accept bid1.
        BidRequest acceptRequest = bidRequest(mover1.getId(), rfq.getId());
        acceptRequest.setStatusId(bidStatusRepository.findByName("ACCEPTED").orElseThrow().getId());
        BidResponse accepted = bidService.update(bid1.getId(), acceptRequest);

        assertThat(accepted.getStatus()).isEqualTo("ACCEPTED");
        assertThat(bidService.findById(bid2.getId()).getStatus()).isEqualTo("REJECTED");
        // Already-withdrawn bids are left alone, not overwritten to REJECTED.
        assertThat(bidService.findById(bid3.getId()).getStatus()).isEqualTo("WITHDRAWN");
    }

    private BidRequest bidRequest(UUID moverId, UUID rfqId) {
        BidRequest request = new BidRequest();
        request.setMoverId(moverId);
        request.setRfqId(rfqId);
        request.setPricingType(PricingType.FIXED);
        request.setBasePriceCents(50000);
        request.setMinHours(0);
        request.setCrewSize(2);
        return request;
    }

    private RfqRequest rfqRequest() {
        RfqRequest request = new RfqRequest();
        request.setServiceId(movingServiceRepository.findByCode("RESIDENTIAL_MOVING").orElseThrow().getId());
        request.setOriginAddress(address("123 Origin St"));
        request.setDestinationAddress(address("456 Destination Ave"));
        request.setMoveDate(LocalDate.now().plusDays(7));
        request.setTimeWindow(TimeWindow.MORNING);
        request.setRoomsToMove(1);
        return request;
    }

    private RfqAddress address(String formattedAddress) {
        return RfqAddress.builder()
                .formattedAddress(formattedAddress)
                .propertyType("house")
                .build();
    }

    private User testUser() {
        String unique = UUID.randomUUID().toString();
        return User.builder()
                .cognitoSub("test-uid-" + unique)
                .email("bid-test-" + unique + "@example.com")
                .firstName("Test")
                .lastName("User")
                .phoneNumber("555-0100")
                .build();
    }

    private Mover testMover() {
        String unique = UUID.randomUUID().toString();
        return Mover.builder()
                .cognitoSub("mover-uid-" + unique)
                .name("Test Mover")
                .email("mover-test-" + unique + "@example.com")
                .build();
    }
}
