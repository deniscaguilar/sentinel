package com.sentinel.eventingestion.application.port.in;

/**
 * RF01/RF02/RF03/RF04/RF05: processa uma mensagem bruta recebida do SQS de
 * entrada. Nunca lança exceção para falhas de validação de negócio (schema
 * inválido, câmera desconhecida/inativa) — essas resultam em persistência em
 * {@code rejected_events} e publicação na dead-letter queue, e o método
 * retorna normalmente. Uma exceção de runtime só é lançada em caso de falha de
 * infraestrutura (banco, fila, chamada ao camera-management-service
 * indisponível) — nesse caso a mensagem de origem não deve ser confirmada
 * (ack) pelo consumidor SQS, conforme RNF02.
 */
public interface IngestEventUseCase {

    void ingest(String rawPayload);
}
