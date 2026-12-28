package ar.buildrr.feedback.ticket;

/** Un ticket cambió de estado, lo haya movido una persona o el flujo de agentes. */
public record EstadoCambiado(Long ticketId, String estado) {
}
