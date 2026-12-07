package ar.buildrr.feedback.ticket.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ComentarioRequest {
  /** HTML del editor (texto enriquecido). */
  @NotBlank(message = "El comentario no puede estar vacío")
  private String contenido;
}
