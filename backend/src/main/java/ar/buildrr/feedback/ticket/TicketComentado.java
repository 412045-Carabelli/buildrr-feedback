package ar.buildrr.feedback.ticket;

import ar.buildrr.feedback.ticket.entity.Producto;

/** Una persona administradora respondió en un ticket en progreso. */
public record TicketComentado(Long id, Producto producto, String contenido) {
}
