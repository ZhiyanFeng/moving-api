package com.lycheetech.movingapi.mover.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.Set;

@Data
public class MoverRegisterRequest {

    @NotBlank
    private String firebaseUid;

    @NotBlank
    @Email
    private String email;

    @NotBlank
    private String name;

    private String companyName;

    @NotBlank
    private String phoneNumber;

    private String address;
    private String description;
    private String avatarUrl;
    private String vehicleUrl;
    private Set<Long> subAreaIds;
    private Set<Long> serviceIds;
    // null/omitted defaults to false.
    private Boolean acceptsLongDistance;
}
