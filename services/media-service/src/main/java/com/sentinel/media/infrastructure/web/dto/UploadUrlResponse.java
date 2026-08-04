package com.sentinel.media.infrastructure.web.dto;

import com.sentinel.media.application.port.in.RequestUploadUrlUseCase.UploadUrlIssued;

public record UploadUrlResponse(String uploadUrl, String s3Key, long expiresIn) {

    public static UploadUrlResponse from(UploadUrlIssued issued) {
        return new UploadUrlResponse(issued.uploadUrl(), issued.s3Key(), issued.expiresInSeconds());
    }
}
