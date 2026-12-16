package com.lycheetech.movingapi.notification.dto;

import com.lycheetech.movingapi.notification.DevicePlatform;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class RegisterDeviceRequest {

    @NotBlank
    private String fcmToken;

    @NotNull
    private DevicePlatform platform;
}
