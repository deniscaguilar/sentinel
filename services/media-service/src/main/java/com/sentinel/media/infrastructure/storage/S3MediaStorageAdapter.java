package com.sentinel.media.infrastructure.storage;

import com.sentinel.media.application.port.out.MediaStoragePort;
import com.sentinel.media.infrastructure.config.MediaStorageProperties;

import org.springframework.stereotype.Component;

import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CopyObjectRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.StorageClass;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.time.Duration;

/**
 * RF01/RF03/RF04/RF05: único adapter que fala com o S3 — nenhum outro serviço
 * acessa o bucket de mídia diretamente (specs/05-media-service-spec.md).
 *
 * RF04 (mudar classe de armazenamento de um objeto já existente) usa
 * self-copy (CopyObjectRequest com a mesma origem/destino e nova
 * storageClass) — é a forma padrão do S3 de transicionar um objeto sem
 * esperar a lifecycle policy nativa, permitindo que o mecanismo seja testado
 * com um prazo curto (critério de aceite do piloto).
 */
@Component
class S3MediaStorageAdapter implements MediaStoragePort {

    private final S3Presigner presigner;
    private final S3Client s3Client;
    private final String bucket;

    S3MediaStorageAdapter(S3Presigner presigner, S3Client s3Client, MediaStorageProperties properties) {
        this.presigner = presigner;
        this.s3Client = s3Client;
        this.bucket = properties.bucket();
    }

    @Override
    public PresignedUpload presignUpload(String s3Key, Duration ttl) {
        PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(bucket)
                .key(s3Key)
                .build();
        PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
                .signatureDuration(ttl)
                .putObjectRequest(putObjectRequest)
                .build();

        PresignedPutObjectRequest presigned = presigner.presignPutObject(presignRequest);
        return new PresignedUpload(presigned.url().toString(), presigned.expiration());
    }

    @Override
    public PresignedDownload presignDownload(String s3Key, Duration ttl) {
        GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket(bucket)
                .key(s3Key)
                .build();
        GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                .signatureDuration(ttl)
                .getObjectRequest(getObjectRequest)
                .build();

        PresignedGetObjectRequest presigned = presigner.presignGetObject(presignRequest);
        return new PresignedDownload(presigned.url().toString(), presigned.expiration());
    }

    @Override
    public void delete(String s3Key) {
        s3Client.deleteObject(DeleteObjectRequest.builder()
                .bucket(bucket)
                .key(s3Key)
                .build());
    }

    @Override
    public void transitionToArchivalStorage(String s3Key) {
        s3Client.copyObject(CopyObjectRequest.builder()
                .sourceBucket(bucket)
                .sourceKey(s3Key)
                .destinationBucket(bucket)
                .destinationKey(s3Key)
                .storageClass(StorageClass.GLACIER_IR)
                .build());
    }
}
