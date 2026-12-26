package com.lycheetech.movingapi.lookup.additionalservice;

import com.lycheetech.movingapi.lookup.additionalservice.dto.AdditionalServiceLookupResponse;
import com.lycheetech.movingapi.lookup.movingservice.MovingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdditionalServiceService {

    private final AdditionalServiceRepository repository;

    // Reference data for the RFQ "create" wizard's "Extra Services" step -
    // see RfqService.getLookups().
    public List<AdditionalServiceLookupResponse> findAllForLookup() {
        return repository.findAllActiveWithMovingServices().stream()
                .map(this::toLookupResponse)
                .toList();
    }

    private AdditionalServiceLookupResponse toLookupResponse(AdditionalService entity) {
        return AdditionalServiceLookupResponse.builder()
                .value(entity.getCode())
                .label(entity.getLabel())
                .applicableServices(entity.getMovingServices().stream()
                        .map(MovingService::getCode)
                        .sorted()
                        .toList())
                .build();
    }
}
