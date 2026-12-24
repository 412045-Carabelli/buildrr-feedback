package ar.buildrr.feedback.flujo;

import ar.buildrr.feedback.auth.AuthenticatedUser;
import ar.buildrr.feedback.flujo.dto.EventoRequest;
import ar.buildrr.feedback.flujo.dto.OficinaResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** Cuelga de /api/tickets para usar la ruta que ya tiene el gateway. */
@RestController
@RequestMapping("/api/tickets/oficina")
@RequiredArgsConstructor
public class OficinaController {

  private final OficinaService service;

  @GetMapping
  public ResponseEntity<OficinaResponse> obtener(@AuthenticationPrincipal AuthenticatedUser usuario) {
    return ResponseEntity.ok(service.obtener(usuario.username()));
  }

  @PostMapping("/eventos")
  public ResponseEntity<Void> registrar(@Valid @RequestBody EventoRequest request,
      @AuthenticationPrincipal AuthenticatedUser usuario) {
    service.registrar(request, usuario.username());
    return ResponseEntity.noContent().build();
  }
}
