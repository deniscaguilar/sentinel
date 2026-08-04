"""Rótulos de classe de objeto usados no envelope de evento (ver
specs/01-edge-agent-spec.md, seção "Metadata por event_type"). Centralizados
aqui para não espalhar strings mágicas entre a camada de aplicação e o
adapter de inferência que faz o mapeamento das classes COCO do modelo YOLOX
para os rótulos de negócio do piloto.
"""

PERSON = "person"
CELL_PHONE = "celular"
ABANDONABLE_OBJECT_CLASSES = frozenset({"mochila", "bolsa", "mala"})
