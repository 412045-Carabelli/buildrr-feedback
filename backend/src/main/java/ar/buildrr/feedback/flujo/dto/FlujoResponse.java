package ar.buildrr.feedback.flujo.dto;

import ar.buildrr.feedback.flujo.Etapa;
import ar.buildrr.feedback.flujo.Modo;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;

import java.time.Instant;

@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public record FlujoResponse(Modo modo, Etapa etapa, int intento, String plan, String nota, String prUrl,
                            String rama, String mergeDevelop, long tokensEntrada, long tokensSalida,
                            Instant actualizadoEn, Integer enEspera) {
}
