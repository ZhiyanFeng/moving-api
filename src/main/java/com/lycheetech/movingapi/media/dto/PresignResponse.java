package com.lycheetech.movingapi.media.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PresignResponse {

    // Short-lived URL the client PUTs the file bytes to directly.
    private String presignedUrl;

    // The S3 object key the client must send back (e.g. in RfqRequest.s3ObjectKeys)
    // once the upload succeeds, so the backend can associate it with a record.
    private String s3ObjectKey;
}
