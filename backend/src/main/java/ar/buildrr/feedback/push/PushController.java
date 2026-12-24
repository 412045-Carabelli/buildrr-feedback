package ar.buildrr.feedback.push;

import ar.buildrr.feedback.auth.AuthenticatedUser;
import ar.buildrr.feedback.push.dto.ClaveResponse;
import ar.buildrr.feedback.push.dto.SuscripcionRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** Cuelga de /api/tickets para usar la ruta que ya tiene el gateway. */
@RestController
@RequestMapping("/api/tickets/push")
@RequiredArgsConstructor
public class PushController {

  private final PushService service;

  @GetMapping("/clave")
  public ResponseEntity<ClaveResponse> clave(@AuthenticationPrincipal AuthenticatedUser usuario) {
    return ResponseEntity.ok(new ClaveResponse(service.clavePublica(usuario.username())));
  }

  @PostMapping("/suscripciones")
  public ResponseEntity<Void> suscribir(@Valid @RequestBody SuscripcionRequest request,
      @AuthenticationPrincipal AuthenticatedUser usuario) {
    service.suscribir(request, usuario.username());
    return ResponseEntity.noContent().build();
  }
}
