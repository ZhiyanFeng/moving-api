package com.lycheetech.movingapi.rfq;

import com.lycheetech.movingapi.auth.firebase.FirebaseUserPrincipal;
import com.lycheetech.movingapi.common.response.ApiResponse;
import com.lycheetech.movingapi.rfq.dto.RfqLookupsResponse;
import com.lycheetech.movingapi.rfq.dto.RfqPhotoBatchRequest;
import com.lycheetech.movingapi.rfq.dto.RfqPhotoRequest;
import com.lycheetech.movingapi.rfq.dto.RfqPhotoResponse;
import com.lycheetech.movingapi.rfq.dto.RfqRequest;
import com.lycheetech.movingapi.rfq.dto.RfqResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/rfqs")
@RequiredArgsConstructor
public class RfqController {

    private final RfqService rfqService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<RfqResponse>>> getAll() {
        return ResponseEntity.ok(ApiResponse.success(rfqService.findAll()));
    }

    @GetMapping("/open")
    public ResponseEntity<ApiResponse<List<RfqResponse>>> getOpen() {
        return ResponseEntity.ok(ApiResponse.success(rfqService.findOpen()));
    }

    // Reference data (moving services, parking types, location tree) for
    // the frontend's "create RFQ" wizard.
    @GetMapping("/lookups")
    public ResponseEntity<ApiResponse<RfqLookupsResponse>> getLookups() {
        return ResponseEntity.ok(ApiResponse.success(rfqService.getLookups()));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<ApiResponse<List<RfqResponse>>> getByUser(@PathVariable UUID userId) {
        return ResponseEntity.ok(ApiResponse.success(rfqService.findByUser(userId)));
    }

    @GetMapping("/user/{userId}/open")
    public ResponseEntity<ApiResponse<List<RfqResponse>>> getOpenByUser(@PathVariable UUID userId) {
        return ResponseEntity.ok(ApiResponse.success(rfqService.findOpenByUser(userId)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<RfqResponse>> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(rfqService.findById(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<RfqResponse>> create(@AuthenticationPrincipal FirebaseUserPrincipal principal,
                                                            @Valid @RequestBody RfqRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("RFQ created", rfqService.create(principal.getUid(), request)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<RfqResponse>> update(@PathVariable UUID id,
                                                           @Valid @RequestBody RfqRequest request) {
        return ResponseEntity.ok(ApiResponse.success("RFQ updated", rfqService.update(id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        rfqService.delete(id);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @GetMapping("/{id}/photos")
    public ResponseEntity<ApiResponse<List<RfqPhotoResponse>>> getPhotos(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(rfqService.findPhotosByRfq(id)));
    }

    @PostMapping("/{id}/photos")
    public ResponseEntity<ApiResponse<RfqPhotoResponse>> addPhoto(@PathVariable UUID id,
                                                                   @Valid @RequestBody RfqPhotoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Photo added", rfqService.addPhoto(id, request)));
    }

    @PostMapping("/{id}/photos/batch")
    public ResponseEntity<ApiResponse<List<RfqPhotoResponse>>> addPhotos(@PathVariable UUID id,
                                                                          @Valid @RequestBody RfqPhotoBatchRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Photos added", rfqService.addPhotos(id, request.getPhotos())));
    }

    @DeleteMapping("/{id}/photos/{photoId}")
    public ResponseEntity<ApiResponse<Void>> deletePhoto(@PathVariable UUID id, @PathVariable UUID photoId) {
        rfqService.deletePhoto(id, photoId);
        return ResponseEntity.ok(ApiResponse.success(null));
    }
}

