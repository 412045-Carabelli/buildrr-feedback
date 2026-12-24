package ar.buildrr.feedback.ticket.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ComentarioResponse {
  private Long id;
  private String contenido;
  private String creadoPor;
  private Instant creadoEn;
  private boolean interno;
}
