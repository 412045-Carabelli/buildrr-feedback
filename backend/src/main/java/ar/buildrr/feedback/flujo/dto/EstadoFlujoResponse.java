package ar.buildrr.feedback.flujo.dto;

import ar.buildrr.feedback.flujo.Etapa;

/** Para marcar en la lista qué está analizado, desarrollado o entregado. Solo admin. */
public record EstadoFlujoResponse(Long ticketId, Etapa etapa) {
}
