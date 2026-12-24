package ar.buildrr.feedback.ticket.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/** Comentario plano del ticket — sin hilos ni respuestas. {@code contenido} es HTML del editor. */
@Entity
@Table(name = "comentario")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Comentario {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "ticket_id", nullable = false)
  private Long ticketId;

  @Column(nullable = false, columnDefinition = "NVARCHAR(MAX)")
  private String contenido;

  @Column(name = "creado_por", nullable = false, length = 100)
  private String creadoPor;

  /** De los agentes o para ellos: solo lo ve un admin. */
  @Column(nullable = false)
  private boolean interno;

  @Column(name = "creado_en")
  private Instant creadoEn;

  @PrePersist
  protected void onCreate() {
    this.creadoEn = Instant.now();
  }
}
