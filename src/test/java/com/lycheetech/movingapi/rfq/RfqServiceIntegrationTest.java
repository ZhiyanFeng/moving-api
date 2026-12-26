package com.lycheetech.movingapi.rfq;

import com.lycheetech.movingapi.rfq.dto.RfqAddress;
import com.lycheetech.movingapi.rfq.dto.RfqRequest;
import com.lycheetech.movingapi.rfq.dto.RfqResponse;
import com.lycheetech.movingapi.rfq.dto.RfqAdditionalServiceResponse;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Exercises the rfqs.is_flexible_date / rfqs.time_window columns and the
 * rfq_additional_services junction end-to-end through RfqService, against
 * the real Postgres instance (Flyway-migrated), so the Hibernate mapping is
 * actually verified rather than just compiled.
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
        request.setAdditionalServices(List.of("ASSEMBLY_DISASSEMBLY", "PACKING_UNPACKING"));

        RfqResponse created = rfqService.create(user.getCognitoSub(), request);

        assertThat(created.isFlexibleDate()).isTrue();
        assertThat(created.getAdditionalServices())
                .extracting(RfqAdditionalServiceResponse::getCode)
                .containsExactlyInAnyOrder("ASSEMBLY_DISASSEMBLY", "PACKING_UNPACKING");

        RfqResponse fetched = rfqService.findById(created.getId());
        assertThat(fetched.isFlexibleDate()).isTrue();
        assertThat(fetched.getAdditionalServices())
                .extracting(RfqAdditionalServiceResponse::getCode)
                .containsExactlyInAnyOrder("ASSEMBLY_DISASSEMBLY", "PACKING_UNPACKING");
    }

    @Test
    void create_defaultsFlexibleDateFalseAndAdditionalServicesEmpty_whenOmitted() {
        User user = userRepository.save(testUser());

        RfqRequest request = baseRequest();
        // isFlexibleDate / additionalServices intentionally left unset.

        RfqResponse created = rfqService.create(user.getCognitoSub(), request);

        assertThat(created.isFlexibleDate()).isFalse();
        assertThat(created.getAdditionalServices()).isEmpty();

        RfqResponse fetched = rfqService.findById(created.getId());
        assertThat(fetched.isFlexibleDate()).isFalse();
        assertThat(fetched.getAdditionalServices()).isEmpty();
    }

    @Test
    void update_changesFlexibleDateAndAdditionalServices() {
        User user = userRepository.save(testUser());
        RfqResponse created = rfqService.create(user.getCognitoSub(), baseRequest());
        assertThat(created.isFlexibleDate()).isFalse();
        assertThat(created.getAdditionalServices()).isEmpty();

        RfqRequest updateRequest = baseRequest();
        updateRequest.setFlexibleDate(true);
        updateRequest.setAdditionalServices(List.of("MOVING_BLANKETS"));

        RfqResponse updated = rfqService.update(created.getId(), updateRequest);

        assertThat(updated.isFlexibleDate()).isTrue();
        assertThat(updated.getAdditionalServices())
                .extracting(RfqAdditionalServiceResponse::getCode)
                .containsExactly("MOVING_BLANKETS");
    }

    @Test
    void create_rejectsUnknownAdditionalServiceCode() {
        User user = userRepository.save(testUser());
        RfqRequest request = baseRequest();
        request.setAdditionalServices(List.of("NOT_A_REAL_CODE"));

        assertThatThrownBy(() -> rfqService.create(user.getCognitoSub(), request))
                .hasMessageContaining("Unknown or inactive additional service code(s)");
    }

    @Test
    void create_rejectsAdditionalServiceNotApplicableToService() {
        User user = userRepository.save(testUser());
        RfqRequest request = baseRequest();
        request.setServiceId(movingServiceRepository.findByCode("TRASH_GARBAGE").orElseThrow().getId());
        request.setAdditionalServices(List.of("ASSEMBLY_DISASSEMBLY"));

        assertThatThrownBy(() -> rfqService.create(user.getCognitoSub(), request))
                .hasMessageContaining("not applicable to the selected moving service");
    }

    @Test
    void expirePastMoveDateRfqs_flipsOpenRfqWithPastMoveDateToExpired_butLeavesFutureRfqOpen() {
        User user = userRepository.save(testUser());

        RfqRequest pastRequest = baseRequest();
        pastRequest.setMoveDate(LocalDate.now().minusDays(1));
        RfqResponse pastRfq = rfqService.create(user.getCognitoSub(), pastRequest);

        RfqRequest futureRequest = baseRequest();
        futureRequest.setMoveDate(LocalDate.now().plusDays(7));
        RfqResponse futureRfq = rfqService.create(user.getCognitoSub(), futureRequest);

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
                .email("rfq-test-" + unique + "@example.com")
                .firstName("Test")
                .lastName("User")
                .phoneNumber("555-0100")
                .build();
    }
}

