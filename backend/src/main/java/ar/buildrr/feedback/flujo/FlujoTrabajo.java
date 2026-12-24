package ar.buildrr.feedback.flujo;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/** Una corrida pendiente o en curso. Se borra cuando la corrida avisa que terminó. */
@Entity
@Table(name = "flujo_trabajo")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FlujoTrabajo {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "ticket_id", nullable = false)
  private Long ticketId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 10)
  private Carril carril;

  @Column(nullable = false, length = 60)
  private String workflow;

  @Column(nullable = false)
  private int intento;

  @Column(length = 10)
  private String accion;

  @Column(length = 150)
  private String rama;

  @Column(name = "merge_develop", length = 64)
  private String mergeDevelop;

  /** Null mientras espera su turno. */
  @Column(name = "lanzado_en")
  private Instant lanzadoEn;
}
