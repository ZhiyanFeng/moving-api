package com.lycheetech.movingapi.media.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * Request to generate a presigned S3 PUT URL for a single file, prior to the
 * client uploading it directly to S3.
 */
@Data
public class PresignRequest {

    @NotBlank
    private String fileName;

    // MIME type, e.g. "image/jpeg". Bound into the presigned PutObjectRequest
    // so S3 enforces it on upload.
    @NotBlank
    private String fileType;
}
