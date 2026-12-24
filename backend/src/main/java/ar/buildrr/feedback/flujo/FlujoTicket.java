package ar.buildrr.feedback.flujo;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "flujo_ticket")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FlujoTicket {
  @Id
  @Column(name = "ticket_id")
  private Long ticketId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private Modo modo;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private Etapa etapa;

  /** Sube con cada decisión: el reporte de una corrida vieja se ignora. */
  @Column(nullable = false)
  private int intento;

  @Column(name = "plan_trabajo", columnDefinition = "NVARCHAR(MAX)")
  private String plan;

  /** Motivo del último rechazo. */
  @Column(columnDefinition = "NVARCHAR(MAX)")
  private String nota;

  @Column(name = "pr_url", length = 300)
  private String prUrl;

  @Column(length = 150)
  private String rama;

  /** Merge a develop que hizo el tester, para revertirlo si se rechaza. */
  @Column(name = "merge_develop", length = 64)
  private String mergeDevelop;

  @Column(name = "tokens_entrada", nullable = false)
  private long tokensEntrada;

  @Column(name = "tokens_salida", nullable = false)
  private long tokensSalida;

  @Column(name = "actualizado_en")
  private Instant actualizadoEn;

  @PrePersist
  @PreUpdate
  protected void marcar() {
    this.actualizadoEn = Instant.now();
  }
}
