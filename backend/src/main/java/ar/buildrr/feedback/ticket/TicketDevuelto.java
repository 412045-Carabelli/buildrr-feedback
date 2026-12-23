package ar.buildrr.feedback.ticket;

import ar.buildrr.feedback.ticket.entity.Producto;

/** Se publica cuando un ticket vuelve de TESTING a EN_PROGRESO; lo escucha NotificadorFlujo. */
public record TicketDevuelto(Long id, Producto producto, String tipo, String titulo, String modulo,
                             String descripcion, String motivo) {
}
