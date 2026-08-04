"""Decorator resiliente sobre EventPublisher (RF05 + RF07): tenta publicar
diretamente; se falhar (rede/broker indisponível), enfileira localmente para
nova tentativa. `drain_pending()` é chamado periodicamente pelo loop
principal (ver main.py) para esvaziar a fila quando a conexão volta.

Fica em infrastructure (não em application) porque é aqui que erros de
rede/hardware são tratados — ver specs/architecture-patterns.md.
"""
from __future__ import annotations

import logging

from edge_agent.application.ports.event_publisher import EventPublisher
from edge_agent.application.ports.event_queue import EventQueue
from edge_agent.domain.detection import DetectionEvent

logger = logging.getLogger(__name__)


class ResilientEventPublisher:
    def __init__(self, delegate: EventPublisher, queue: EventQueue) -> None:
        self._delegate = delegate
        self._queue = queue

    def publish(self, event: DetectionEvent) -> None:
        try:
            self._delegate.publish(event)
        except Exception:
            logger.warning(
                "Falha ao publicar evento %s, enfileirando localmente (RF07)",
                event.event_id,
                exc_info=True,
            )
            self._queue.enqueue(event)

    def drain_pending(self) -> int:
        """Tenta publicar cada evento pendente, na ordem em que foram
        enfileirados; remove da fila em caso de sucesso. Para no primeiro
        erro (indica que a conexão ainda está indisponível, evitando
        percorrer a fila inteira inutilmente) — retorna a quantidade
        publicada com sucesso até então.
        """
        published = 0
        for event in self._queue.pending():
            try:
                self._delegate.publish(event)
            except Exception:
                logger.debug(
                    "Ainda sem conexão ao publicar evento %s, mantido na fila",
                    event.event_id,
                )
                break
            self._queue.remove(event.event_id)
            published += 1
        return published
