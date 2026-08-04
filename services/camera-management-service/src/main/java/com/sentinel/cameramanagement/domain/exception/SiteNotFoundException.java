package com.sentinel.cameramanagement.domain.exception;

import java.util.UUID;

public class SiteNotFoundException extends RuntimeException {

    public SiteNotFoundException(UUID siteId) {
        super("Site não encontrado: " + siteId);
    }
}
