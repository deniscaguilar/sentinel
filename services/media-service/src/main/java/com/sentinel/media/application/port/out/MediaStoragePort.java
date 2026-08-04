package com.sentinel.media.application.port.out;

import java.time.Duration;
import java.time.Instant;

/** O que os usecases precisam do armazenamento de objetos (S3) — implementado em infrastructure/storage. */
public interface MediaStoragePort {

    PresignedUpload presignUpload(String s3Key, Duration ttl);

    PresignedDownload presignDownload(String s3Key, Duration ttl);

    void delete(String s3Key);

    /** RF04: move o objeto para a classe de armazenamento mais barata (Glacier Instant Retrieval). */
    void transitionToArchivalStorage(String s3Key);

    record PresignedUpload(String url, Instant expiresAt) {
    }

    record PresignedDownload(String url, Instant expiresAt) {
    }
}
