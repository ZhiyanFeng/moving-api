package com.lycheetech.movingapi.rfq;

import com.lycheetech.movingapi.rfq.dto.RfqAddress;
import com.lycheetech.movingapi.rfq.dto.RfqRequest;
import com.lycheetech.movingapi.rfq.dto.RfqResponse;
import com.lycheetech.movingapi.user.User;
import com.lycheetech.movingapi.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Exercises the rfqs.is_flexible_date / rfqs.additional_services JSONB
 * columns end-to-end through RfqService, against the real Postgres instance
 * (Flyway-migrated), so the Hibernate JSON mapping is actually verified
 * rather than just compiled.
 */
@SpringBootTest
@Transactional
class RfqServiceIntegrationTest {

    @Autowired
    private RfqService rfqService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private com.lycheetech.movingapi.lookup.movingservice.MovingServiceRepository movingServiceRepository;

    @Test
    void createAndRetrieve_persistsFlexibleDateAndAdditionalServices() {
        User user = userRepository.save(testUser());

        RfqRequest request = baseRequest();
        request.setFlexibleDate(true);
        request.setAdditionalServices(List.of(
                AdditionalServiceType.FURNITURE_DISASSEMBLY,
                AdditionalServiceType.PACKING_HELP));

        RfqResponse created = rfqService.create(user.getFirebaseUid(), request);

        assertThat(created.isFlexibleDate()).isTrue();
        assertThat(created.getAdditionalServices())
                .containsExactly(AdditionalServiceType.FURNITURE_DISASSEMBLY, AdditionalServiceType.PACKING_HELP);

        RfqResponse fetched = rfqService.findById(created.getId());
        assertThat(fetched.isFlexibleDate()).isTrue();
        assertThat(fetched.getAdditionalServices())
                .containsExactly(AdditionalServiceType.FURNITURE_DISASSEMBLY, AdditionalServiceType.PACKING_HELP);
    }

    @Test
    void create_defaultsFlexibleDateFalseAndAdditionalServicesEmpty_whenOmitted() {
        User user = userRepository.save(testUser());

        RfqRequest request = baseRequest();
        // isFlexibleDate / additionalServices intentionally left unset.

        RfqResponse created = rfqService.create(user.getFirebaseUid(), request);

        assertThat(created.isFlexibleDate()).isFalse();
        assertThat(created.getAdditionalServices()).isEmpty();

        RfqResponse fetched = rfqService.findById(created.getId());
        assertThat(fetched.isFlexibleDate()).isFalse();
        assertThat(fetched.getAdditionalServices()).isEmpty();
    }

    @Test
    void update_changesFlexibleDateAndAdditionalServices() {
        User user = userRepository.save(testUser());
        RfqResponse created = rfqService.create(user.getFirebaseUid(), baseRequest());
        assertThat(created.isFlexibleDate()).isFalse();
        assertThat(created.getAdditionalServices()).isEmpty();

        RfqRequest updateRequest = baseRequest();
        updateRequest.setFlexibleDate(true);
        updateRequest.setAdditionalServices(List.of(AdditionalServiceType.MOVING_BLANKETS));

        RfqResponse updated = rfqService.update(created.getId(), updateRequest);

        assertThat(updated.isFlexibleDate()).isTrue();
        assertThat(updated.getAdditionalServices()).containsExactly(AdditionalServiceType.MOVING_BLANKETS);
    }

    @Test
    void expirePastMoveDateRfqs_flipsOpenRfqWithPastMoveDateToExpired_butLeavesFutureRfqOpen() {
        User user = userRepository.save(testUser());

        RfqRequest pastRequest = baseRequest();
        pastRequest.setMoveDate(LocalDate.now().minusDays(1));
        RfqResponse pastRfq = rfqService.create(user.getFirebaseUid(), pastRequest);

        RfqRequest futureRequest = baseRequest();
        futureRequest.setMoveDate(LocalDate.now().plusDays(7));
        RfqResponse futureRfq = rfqService.create(user.getFirebaseUid(), futureRequest);

        int expiredCount = rfqService.expirePastMoveDateRfqs();

        assertThat(expiredCount).isEqualTo(1);
        assertThat(rfqService.findById(pastRfq.getId()).getStatus()).isEqualTo("EXPIRED");
        assertThat(rfqService.findById(futureRfq.getId()).getStatus()).isEqualTo("OPEN");
    }

    private RfqRequest baseRequest() {
        RfqRequest request = new RfqRequest();
        request.setServiceId(movingServiceRepository.findByCode("RESIDENTIAL_MOVING").orElseThrow().getId());
        request.setOriginAddress(address("123 Origin St"));
        request.setDestinationAddress(address("456 Destination Ave"));
        request.setMoveDate(LocalDate.now().plusDays(7));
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
                .firebaseUid("test-uid-" + unique)
                .email("rfq-test-" + unique + "@example.com")
                .firstName("Test")
                .lastName("User")
                .phoneNumber("555-0100")
                .build();
    }
}
