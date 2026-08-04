package com.sentinel.media.infrastructure.web.dto;

import com.sentinel.media.application.port.in.GetViewUrlUseCase.ViewUrlIssued;

public record ViewUrlResponse(String viewUrl, long expiresIn) {

    public static ViewUrlResponse from(ViewUrlIssued issued) {
        return new ViewUrlResponse(issued.viewUrl(), issued.expiresInSeconds());
    }
}
