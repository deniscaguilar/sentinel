package com.sentinel.media.application.port.in;

/** RF04: aplica a política de retenção (transição de classe de armazenamento e exclusão por expiração). */
public interface ApplyRetentionPolicyUseCase {

    RetentionResult applyRetentionPolicy();

    record RetentionResult(int transitionedToArchival, int deleted) {
    }
}
