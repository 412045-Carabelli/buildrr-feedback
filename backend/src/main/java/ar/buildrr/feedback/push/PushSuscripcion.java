package ar.buildrr.feedback.push;

import jakarta.persistence.*;
import lombok.*;

/** Un navegador o teléfono que pidió recibir avisos. */
@Entity
@Table(name = "push_suscripcion")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PushSuscripcion {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  private String username;

  private String endpoint;

  private String p256dh;

  private String auth;
}
