package ar.buildrr.feedback.flujo.dto;

import ar.buildrr.feedback.flujo.Etapa;
import jakarta.validation.constraints.NotNull;

/** Lo que informa una corrida de los agentes. Los campos nulos no pisan lo guardado. */
public record ReporteRequest(int intento, @NotNull Etapa etapa, String plan, String prUrl, String rama,
                             String mergeDevelop, long tokensEntrada, long tokensSalida) {
}
