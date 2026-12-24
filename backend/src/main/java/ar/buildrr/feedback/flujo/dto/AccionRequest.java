package ar.buildrr.feedback.flujo.dto;

import ar.buildrr.feedback.flujo.Accion;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AccionRequest(@NotNull Accion accion, @Size(max = 10_000) String nota) {
}
