package ar.buildrr.feedback.flujo;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "flujo_evento")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FlujoEvento {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, length = 30)
  private String agente;

  @Column(nullable = false, length = 10)
  private String evento;

  @Column(length = 100)
  private String tarea;

  @Column(name = "tokens_entrada", nullable = false)
  private long tokensEntrada;

  @Column(name = "tokens_salida", nullable = false)
  private long tokensSalida;

  /** Porcentaje usado de la ventana de 5 horas del plan, si la corrida lo informó. */
  @Column(name = "uso_5h", precision = 5, scale = 1)
  private BigDecimal uso5h;

  @Column(name = "uso_7d", precision = 5, scale = 1)
  private BigDecimal uso7d;

  @Column(name = "creado_en", nullable = false)
  private Instant creadoEn;
}
