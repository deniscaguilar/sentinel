package com.sentinel.media.infrastructure.web.controller;

import com.sentinel.media.application.port.in.ConfirmUploadUseCase;
import com.sentinel.media.application.port.in.DeleteMediaUseCase;
import com.sentinel.media.application.port.in.GetViewUrlUseCase;
import com.sentinel.media.application.port.in.RequestUploadUrlUseCase;
import com.sentinel.media.infrastructure.web.dto.ConfirmUploadRequest;
import com.sentinel.media.infrastructure.web.dto.MediaFileResponse;
import com.sentinel.media.infrastructure.web.dto.UploadUrlRequest;
import com.sentinel.media.infrastructure.web.dto.UploadUrlResponse;
import com.sentinel.media.infrastructure.web.dto.ViewUrlResponse;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/media")
public class MediaController {

    private final RequestUploadUrlUseCase requestUploadUrlUseCase;
    private final ConfirmUploadUseCase confirmUploadUseCase;
    private final GetViewUrlUseCase getViewUrlUseCase;
    private final DeleteMediaUseCase deleteMediaUseCase;

    public MediaController(
            RequestUploadUrlUseCase requestUploadUrlUseCase,
            ConfirmUploadUseCase confirmUploadUseCase,
            GetViewUrlUseCase getViewUrlUseCase,
            DeleteMediaUseCase deleteMediaUseCase) {
        this.requestUploadUrlUseCase = requestUploadUrlUseCase;
        this.confirmUploadUseCase = confirmUploadUseCase;
        this.getViewUrlUseCase = getViewUrlUseCase;
        this.deleteMediaUseCase = deleteMediaUseCase;
    }

    @PostMapping("/upload-url")
    public UploadUrlResponse requestUploadUrl(@Valid @RequestBody UploadUrlRequest request) {
        return UploadUrlResponse.from(requestUploadUrlUseCase.requestUploadUrl(request.eventId()));
    }

    @PostMapping("/confirm")
    public ResponseEntity<MediaFileResponse> confirmUpload(@Valid @RequestBody ConfirmUploadRequest request) {
        MediaFileResponse response = MediaFileResponse.from(confirmUploadUseCase.confirmUpload(
                request.eventId(), request.s3Key(), request.sizeBytes(), request.contentType()));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{eventId}/view-url")
    public ViewUrlResponse getViewUrl(@PathVariable UUID eventId) {
        return ViewUrlResponse.from(getViewUrlUseCase.getViewUrl(eventId));
    }

    /** RF05: exclusão antecipada de mídia (compliance/LGPD). */
    @DeleteMapping("/{eventId}")
    public ResponseEntity<Void> deleteMedia(@PathVariable UUID eventId) {
        deleteMediaUseCase.deleteMedia(eventId);
        return ResponseEntity.noContent().build();
    }
}
