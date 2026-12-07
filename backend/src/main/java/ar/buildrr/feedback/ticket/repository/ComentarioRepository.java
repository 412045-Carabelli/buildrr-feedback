package ar.buildrr.feedback.ticket.repository;

import ar.buildrr.feedback.ticket.entity.Comentario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ComentarioRepository extends JpaRepository<Comentario, Long> {
  List<Comentario> findByTicketIdOrderByCreadoEnAsc(Long ticketId);
}
