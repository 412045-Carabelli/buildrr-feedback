package ar.buildrr.feedback.flujo;

/** Los agentes terminaron de desarrollar un ticket, bien o mal. */
public record DesarrolloTerminado(Long ticketId, String titulo, boolean conError) {
}
