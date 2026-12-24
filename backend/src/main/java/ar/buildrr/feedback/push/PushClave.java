package ar.buildrr.feedback.push;

import jakarta.persistence.*;
import lombok.*;

/** El par VAPID de este servidor. Hay una sola fila. */
@Entity
@Table(name = "push_clave")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PushClave {

  @Id
  private Integer id;

  private String publica;

  private String privada;
}
