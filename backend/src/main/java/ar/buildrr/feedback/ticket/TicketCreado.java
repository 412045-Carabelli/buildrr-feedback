package ar.buildrr.feedback.ticket;

import ar.buildrr.feedback.ticket.entity.Producto;

/** Se publica al crear un ticket; lo escucha NotificadorFlujo una vez confirmado. */
public record TicketCreado(Long id, Producto producto, String tipo, String titulo, String modulo,
                           String descripcion) {
}
