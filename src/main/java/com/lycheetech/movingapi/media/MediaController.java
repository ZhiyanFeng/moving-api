package com.lycheetech.movingapi.media;

import com.lycheetech.movingapi.common.response.ApiResponse;
import com.lycheetech.movingapi.media.dto.PresignRequest;
import com.lycheetech.movingapi.media.dto.PresignResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Generic media-upload infrastructure, independent of any domain (RFQ, mover
 * profile, etc). Domain controllers only ever receive back the resulting
 * {@code s3ObjectKey} from their clients; this controller never stores or
 * looks up domain records itself.
 */
@RestController
@RequestMapping("/api/v1/media")
@RequiredArgsConstructor
public class MediaController {

    private final MediaService mediaService;

    @PostMapping("/presign")
    public ResponseEntity<ApiResponse<PresignResponse>> presign(@Valid @RequestBody PresignRequest request) {
        return ResponseEntity.ok(ApiResponse.success(mediaService.generatePresignedUrl(request)));
    }
}
