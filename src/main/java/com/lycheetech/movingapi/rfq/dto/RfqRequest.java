package com.lycheetech.movingapi.rfq.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import com.lycheetech.movingapi.rfq.AdditionalServiceType;

import java.time.LocalDate;
import java.util.List;

@Data
public class RfqRequest {

    private Long serviceId;

    private Long statusId;

    @NotNull
    @Valid
    private RfqAddress originAddress;

    @NotNull
    @Valid
    private RfqAddress destinationAddress;

    @NotNull
    @Future
    private LocalDate moveDate;

    // Customer can indicate they're open to shifting moveDate by a couple of
    // days; defaults to false (not flexible) when omitted.
    private boolean isFlexibleDate;

    private String notes;

    @Valid
    private List<SpecialtyItem> specialtyItems;

    // Optional extra services the customer selected (e.g. packing help);
    // defaults to an empty list in the service layer when omitted.
    private List<AdditionalServiceType> additionalServices;

    // S3 object keys collected from the wizard's presign-and-upload steps,
    // submitted together at final RFQ creation so photos are attached
    // atomically with the RFQ record. Order in this list fixes displayOrder.
    private List<String> s3ObjectKeys;
}

