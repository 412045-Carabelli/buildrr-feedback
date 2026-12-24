package ar.buildrr.feedback.flujo.dto;

import ar.buildrr.feedback.flujo.Etapa;
import ar.buildrr.feedback.flujo.Modo;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record OficinaResponse(List<Agente> agentes, List<Ticket> tickets, Consumo consumo) {

  /** Solo vienen los que están trabajando. */
  @JsonInclude(JsonInclude.Include.NON_NULL)
  public record Agente(String id, Long ticketId, String tarea) {
  }

  /** Tickets abiertos de SGO; etapa nula si todavía no se decidió quién lo resuelve. */
  @JsonInclude(JsonInclude.Include.NON_NULL)
  public record Ticket(Long id, String titulo, Modo modo, Etapa etapa, Integer enEspera, String prUrl) {
  }

  @JsonInclude(JsonInclude.Include.NON_NULL)
  public record Consumo(List<Dia> dias, BigDecimal uso5h, BigDecimal uso7d) {
  }

  public record Dia(LocalDate fecha, long tokens) {
  }
}
