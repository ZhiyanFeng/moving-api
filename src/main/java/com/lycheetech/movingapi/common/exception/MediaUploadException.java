package com.lycheetech.movingapi.common.exception;

/**
 * Thrown when generating an S3 presigned URL (or any other media-signing
 * operation) fails. Mapped to 502 Bad Gateway by {@link GlobalExceptionHandler}
 * since the failure originates from the upstream S3 dependency, not bad
 * client input.
 */
public class MediaUploadException extends RuntimeException {
    public MediaUploadException(String message) {
        super(message);
    }

    public MediaUploadException(String message, Throwable cause) {
        super(message, cause);
    }
}
