package ar.buildrr.feedback.flujo;

import ar.buildrr.feedback.auth.AuthenticatedUser;
import ar.buildrr.feedback.flujo.dto.EstadoFlujoResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class EstadoFlujoController {

  private final FlujoService service;

  @GetMapping("/api/tickets/flujos")
  public ResponseEntity<List<EstadoFlujoResponse>> estados(@AuthenticationPrincipal AuthenticatedUser usuario) {
    return ResponseEntity.ok(service.estados(usuario.username()));
  }
}
