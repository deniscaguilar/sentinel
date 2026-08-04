package com.sentinel.media.domain.model;

/**
 * Classe de armazenamento do arquivo, em termos de negócio (RF04) — mapeada
 * para a classe de armazenamento S3 correspondente na camada de infraestrutura,
 * mantendo o domínio livre de nomenclatura específica do AWS SDK.
 */
public enum MediaStorageClass {
    STANDARD,
    GLACIER_INSTANT_RETRIEVAL
}
