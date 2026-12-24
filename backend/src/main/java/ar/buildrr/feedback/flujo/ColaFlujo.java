package ar.buildrr.feedback.flujo;

import ar.buildrr.feedback.ticket.exception.TicketInvalidoException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Lanza los trabajos pendientes, de a uno por carril y en el orden en que se pidieron. */
@Slf4j
@Component
public class ColaFlujo {

  /** Una corrida que no avisó en este tiempo se da por muerta, para no trabar la cola. */
  static final Duration VENCE = Duration.ofHours(3);

  private final FlujoTrabajoRepository trabajos;
  private final FlujoTicketRepository flujos;
  private final LanzadorFlujo lanzador;
  private final TransactionTemplate transaccion;

  public ColaFlujo(FlujoTrabajoRepository trabajos, FlujoTicketRepository flujos, LanzadorFlujo lanzador,
                   PlatformTransactionManager manager) {
    this.trabajos = trabajos;
    this.flujos = flujos;
    this.lanzador = lanzador;
    this.transaccion = new TransactionTemplate(manager);
    // Se llama después del commit que la disparó: necesita su propia transacción.
    this.transaccion.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
  }

  @TransactionalEventListener
  public void alCambiar(ColaCambio cambio) {
    avanzar();
  }

  @Scheduled(fixedDelay = 300_000, initialDelay = 60_000)
  public void revisar() {
    avanzar();
  }

  public synchronized void avanzar() {
    transaccion.executeWithoutResult(estado -> {
      Map<Carril, FlujoTrabajo> enCurso = new HashMap<>();
      for (FlujoTrabajo t : trabajos.findAllByOrderByIdAsc()) {
        if (t.getLanzadoEn() == null) continue;
        if (t.getLanzadoEn().isBefore(Instant.now().minus(VENCE))) {
          fallar(t, "no avisó que terminó");
        } else {
          enCurso.put(t.getCarril(), t);
        }
      }
      for (FlujoTrabajo t : trabajos.findAllByOrderByIdAsc()) {
        if (t.getLanzadoEn() != null || enCurso.containsKey(t.getCarril())) continue;
        try {
          lanzador.lanzar(t.getWorkflow(), entradas(t));
          t.setLanzadoEn(Instant.now());
          trabajos.save(t);
          enCurso.put(t.getCarril(), t);
        } catch (TicketInvalidoException e) {
          fallar(t, e.getMessage());
        }
      }
    });
  }

  private void fallar(FlujoTrabajo trabajo, String motivo) {
    log.warn("Flujo: {} del ticket {}: {}", trabajo.getWorkflow(), trabajo.getTicketId(), motivo);
    trabajos.delete(trabajo);
    flujos.findById(trabajo.getTicketId())
        .filter(f -> f.getIntento() == trabajo.getIntento() && f.getEtapa() != Etapa.MANUAL)
        .ifPresent(f -> {
          f.setEtapa(Etapa.FALLO);
          flujos.save(f);
        });
  }

  private static Map<String, String> entradas(FlujoTrabajo t) {
    Map<String, String> inputs = new LinkedHashMap<>();
    inputs.put("ticket", String.valueOf(t.getTicketId()));
    inputs.put("intento", String.valueOf(t.getIntento()));
    inputs.put("trabajo", String.valueOf(t.getId()));
    if (t.getAccion() != null) {
      inputs.put("accion", t.getAccion());
      inputs.put("rama", t.getRama() == null ? "" : t.getRama());
      inputs.put("merge_develop", t.getMergeDevelop() == null ? "" : t.getMergeDevelop());
    }
    return inputs;
  }
}
