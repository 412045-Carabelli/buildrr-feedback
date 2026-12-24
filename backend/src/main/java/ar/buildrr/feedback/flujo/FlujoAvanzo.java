package ar.buildrr.feedback.flujo;

/** Una corrida de los agentes movió un ticket de etapa. */
public record FlujoAvanzo(Long ticketId, String titulo, Etapa anterior, Etapa etapa) {
}
