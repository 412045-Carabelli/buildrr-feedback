package ar.buildrr.feedback.flujo;

import ar.buildrr.feedback.auth.AuthenticatedUser;
import ar.buildrr.feedback.flujo.dto.AccionRequest;
import ar.buildrr.feedback.flujo.dto.FlujoResponse;
import ar.buildrr.feedback.flujo.dto.ReporteRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** Cuelga de /api/tickets para usar la ruta que ya tiene el gateway. */
@RestController
@RequestMapping("/api/tickets/{id}/flujo")
@RequiredArgsConstructor
public class FlujoController {

  private final FlujoService service;

  @GetMapping
  public ResponseEntity<FlujoResponse> obtener(@PathVariable Long id,
      @AuthenticationPrincipal AuthenticatedUser usuario) {
    return ResponseEntity.ok(service.obtener(id, usuario.username()));
  }

  @PostMapping
  public ResponseEntity<FlujoResponse> decidir(@PathVariable Long id, @Valid @RequestBody AccionRequest request,
      @AuthenticationPrincipal AuthenticatedUser usuario) {
    return ResponseEntity.ok(service.decidir(id, request, usuario.username()));
  }

  /** La corrida avisa que terminó para que arranque la siguiente de la cola. */
  @DeleteMapping("/trabajos/{trabajoId}")
  public ResponseEntity<Void> terminar(@PathVariable Long id, @PathVariable Long trabajoId,
      @AuthenticationPrincipal AuthenticatedUser usuario) {
    service.terminar(id, trabajoId, usuario.username());
    return ResponseEntity.noContent().build();
  }

  @PutMapping
  public ResponseEntity<FlujoResponse> reportar(@PathVariable Long id, @Valid @RequestBody ReporteRequest request,
      @AuthenticationPrincipal AuthenticatedUser usuario) {
    return ResponseEntity.ok(service.reportar(id, request, usuario.username()));
  }
}
