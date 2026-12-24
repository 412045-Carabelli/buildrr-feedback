package ar.buildrr.feedback.push;

import ar.buildrr.feedback.flujo.FlujoAvanzo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/** Avisa al teléfono cuando los agentes terminan un paso, ya guardado el resultado. */
@Component
@RequiredArgsConstructor
class AvisoFlujo {

  private final PushService push;

  @TransactionalEventListener
  public void alAvanzar(FlujoAvanzo avance) {
    String titulo = titulo(avance);
    if (titulo != null) {
      push.avisarAdmins(titulo, "#" + avance.ticketId() + " " + avance.titulo(), "/tickets/" + avance.ticketId());
    }
  }

  /** Depende de dónde venía: "para revisar" después de cerrar es un merge que no salió. */
  static String titulo(FlujoAvanzo a) {
    return switch (a.anterior()) {
      case ANALIZANDO -> switch (a.etapa()) {
        case PLAN_LISTO -> "Plan listo para aprobar";
        case PREGUNTAS -> "Los agentes tienen preguntas";
        case FALLO -> "Falló el análisis";
        default -> null;
      };
      case DESARROLLANDO -> switch (a.etapa()) {
        case REVISAR -> "Desarrollo listo para revisar";
        case FALLO -> "Falló el desarrollo";
        default -> null;
      };
      case CERRANDO -> switch (a.etapa()) {
        case APROBADO -> "Mergeado a main: ya casi se puede desplegar";
        case REVISAR -> "No se pudo mergear a main";
        default -> null;
      };
      default -> null;
    };
  }
}
