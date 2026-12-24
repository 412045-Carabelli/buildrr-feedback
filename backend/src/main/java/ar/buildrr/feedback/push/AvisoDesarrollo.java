package ar.buildrr.feedback.push;

import ar.buildrr.feedback.flujo.DesarrolloTerminado;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/** Avisa al teléfono cuando los agentes terminan un desarrollo, ya guardado el resultado. */
@Component
@RequiredArgsConstructor
class AvisoDesarrollo {

  private final PushService push;

  @TransactionalEventListener
  public void alTerminar(DesarrolloTerminado fin) {
    push.avisarAdmins(
        fin.conError() ? "Falló un desarrollo" : "Desarrollo listo para revisar",
        "#" + fin.ticketId() + " " + fin.titulo(),
        "/tickets/" + fin.ticketId());
  }
}
