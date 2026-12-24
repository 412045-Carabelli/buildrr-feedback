package ar.buildrr.feedback.flujo.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** "consumo" solo suma tokens; "inicio", "fin" y "error" además cambian si el agente está trabajando. */
public record EventoRequest(@NotNull @Pattern(regexp = "flujo|comercial") String agente,
                            @NotNull @Pattern(regexp = "inicio|fin|error|consumo") String evento,
                            @Size(max = 100) String tarea,
                            @Min(0) long tokensEntrada,
                            @Min(0) long tokensSalida,
                            BigDecimal uso5h,
                            BigDecimal uso7d) {
}
