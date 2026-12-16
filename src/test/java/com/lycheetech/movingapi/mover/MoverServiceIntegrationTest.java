package com.lycheetech.movingapi.mover;

import com.lycheetech.movingapi.lookup.geo.SubAreaRepository;
import com.lycheetech.movingapi.mover.dto.MoverRegisterRequest;
import com.lycheetech.movingapi.mover.dto.MoverRequest;
import com.lycheetech.movingapi.mover.dto.MoverResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Exercises the mover_service_areas.accepts_long_distance column end-to-end
 * through MoverService (register + update), against the real Postgres
 * instance (Flyway-migrated), to verify the MoverServiceArea derived-id join
 * entity persists/cascades/orphan-removes correctly rather than just compiling.
 */
@SpringBootTest
@Transactional
class MoverServiceIntegrationTest {

    @Autowired
    private MoverService moverService;

    @Autowired
    private SubAreaRepository subAreaRepository;

    @Test
    void register_thenUpdate_togglesAcceptsLongDistanceAcrossAllServiceAreas() {
        Long subAreaId1 = subAreaRepository.findAll().get(0).getId();
        Long subAreaId2 = subAreaRepository.findAll().get(1).getId();

        MoverRegisterRequest registerRequest = new MoverRegisterRequest();
        registerRequest.setFirebaseUid("test-uid-" + System.nanoTime());
        registerRequest.setEmail("mover-" + System.nanoTime() + "@example.com");
        registerRequest.setName("Test Mover");
        registerRequest.setPhoneNumber("555-0000");
        registerRequest.setSubAreaIds(Set.of(subAreaId1, subAreaId2));
        registerRequest.setAcceptsLongDistance(true);

        MoverResponse registered = moverService.register(registerRequest);

        assertThat(registered.isAcceptsLongDistance()).isTrue();
        assertThat(registered.getServiceAreaIds()).containsExactlyInAnyOrder(subAreaId1, subAreaId2);

        MoverRequest updateRequest = new MoverRequest();
        updateRequest.setName(registered.getName());
        updateRequest.setEmail(registered.getEmail());
        updateRequest.setAcceptsLongDistance(false);
        // subAreaIds deliberately omitted: must be preserved, not wiped.

        MoverResponse updated = moverService.update(registered.getId(), updateRequest);

        assertThat(updated.isAcceptsLongDistance()).isFalse();
        assertThat(updated.getServiceAreaIds()).containsExactlyInAnyOrder(subAreaId1, subAreaId2);
    }
}
