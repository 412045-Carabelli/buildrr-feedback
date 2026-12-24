package ar.buildrr.feedback.flujo;

import ar.buildrr.feedback.flujo.dto.AccionRequest;
import ar.buildrr.feedback.flujo.dto.FlujoResponse;
import ar.buildrr.feedback.flujo.dto.ReporteRequest;
import ar.buildrr.feedback.ticket.TicketComentado;
import ar.buildrr.feedback.ticket.TicketService;
import ar.buildrr.feedback.ticket.dto.CambiarEstadoRequest;
import ar.buildrr.feedback.ticket.dto.TicketResponse;
import ar.buildrr.feedback.ticket.entity.Producto;
import ar.buildrr.feedback.ticket.exception.AccesoDenegadoException;
import ar.buildrr.feedback.ticket.exception.TicketInvalidoException;
import ar.buildrr.feedback.usuarioaplicacion.UsuarioAplicacionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Decide qué hacen los agentes con un ticket según lo que elige un admin y lo que informan las corridas.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class FlujoService {

  private static final String ANALISIS = "agentes-analisis.yml";
  private static final String DESARROLLO = "agentes-desarrollo.yml";
  private static final String CIERRE = "agentes-cierre.yml";
  /** Con una corrida en curso solo se puede pasar a manual. */
  private static final Set<Etapa> OCUPADO = Set.of(Etapa.ANALIZANDO, Etapa.DESARROLLANDO, Etapa.CERRANDO);

  private final FlujoTicketRepository repository;
  private final TicketService ticketService;
  private final UsuarioAplicacionService usuarioAplicacionService;
  private final LanzadorFlujo lanzador;

  @Transactional(readOnly = true)
  public FlujoResponse obtener(Long ticketId, String username) {
    validarAdmin(ticketId, username);
    return repository.findById(ticketId).map(this::toResponse).orElse(null);
  }

  public FlujoResponse decidir(Long ticketId, AccionRequest request, String username) {
    TicketResponse ticket = validarAdmin(ticketId, username);
    FlujoTicket flujo = repository.findById(ticketId).orElseGet(() -> FlujoTicket.builder()
        .ticketId(ticketId).modo(Modo.MANUAL).etapa(Etapa.MANUAL).build());

    switch (request.accion()) {
      case MANUAL -> aManual(flujo);
      case AGENTES -> analizar(flujo, ticket, Modo.AGENTES, username);
      case AGENTES_TESTER -> analizar(flujo, ticket, Modo.AGENTES_TESTER, username);
      case APROBAR -> aprobar(flujo);
      case RECHAZAR -> rechazar(flujo, request.nota());
    }
    return toResponse(repository.save(flujo));
  }

  /** Lo llaman las corridas al terminar cada paso. */
  public FlujoResponse reportar(Long ticketId, ReporteRequest reporte, String username) {
    TicketResponse ticket = validarAdmin(ticketId, username);
    FlujoTicket flujo = repository.findById(ticketId)
        .orElseThrow(() -> new TicketInvalidoException("El ticket no tiene agentes asignados"));
    flujo.setTokensEntrada(flujo.getTokensEntrada() + reporte.tokensEntrada());
    flujo.setTokensSalida(flujo.getTokensSalida() + reporte.tokensSalida());

    // Una corrida que ya no corresponde (cambió la decisión) solo suma lo que gastó.
    if (reporte.intento() == flujo.getIntento() && flujo.getEtapa() != Etapa.MANUAL) {
      flujo.setEtapa(reporte.etapa());
      if (reporte.plan() != null) flujo.setPlan(reporte.plan());
      if (reporte.prUrl() != null) flujo.setPrUrl(reporte.prUrl());
      if (reporte.rama() != null) flujo.setRama(reporte.rama());
      if (reporte.mergeDevelop() != null) flujo.setMergeDevelop(reporte.mergeDevelop());
      if (reporte.etapa() == Etapa.APROBADO && "EN_PROGRESO".equals(ticket.getEstado())) {
        ticketService.cambiarEstado(ticketId, new CambiarEstadoRequest("TESTING",
            "Los agentes lo pasaron a la versión principal; se puede probar cuando se despliegue."), username);
      }
    }
    return toResponse(repository.save(flujo));
  }

  /** Una respuesta del admin a las preguntas del analista vuelve a analizar. */
  @EventListener
  public void alComentar(TicketComentado comentario) {
    repository.findById(comentario.id())
        .filter(f -> f.getEtapa() == Etapa.PREGUNTAS)
        .ifPresent(flujo -> {
          try {
            lanzar(flujo, ANALISIS, Etapa.ANALIZANDO);
          } catch (TicketInvalidoException e) {
            // El comentario se guarda igual.
            log.warn("Flujo: {}", e.getMessage());
            flujo.setEtapa(Etapa.FALLO);
          }
          repository.save(flujo);
        });
  }

  private void analizar(FlujoTicket flujo, TicketResponse ticket, Modo modo, String username) {
    exigirLibre(flujo);
    if (flujo.getEtapa() == Etapa.REVISAR) {
      throw new TicketInvalidoException("Primero aprobá, rechazá o pasá a manual el desarrollo pendiente");
    }
    // Si quedó un desarrollo sin aprobar de antes (por ejemplo tras un fallo), se descarta.
    if (tienePendiente(flujo)) {
      descartar(flujo);
    }
    flujo.setModo(modo);
    flujo.setPlan(null);
    flujo.setNota(null);
    flujo.setPrUrl(null);
    flujo.setRama(null);
    flujo.setMergeDevelop(null);
    lanzar(flujo, ANALISIS, Etapa.ANALIZANDO);
    if ("NUEVO".equals(ticket.getEstado())) {
      ticketService.cambiarEstado(ticket.getId(), new CambiarEstadoRequest("EN_PROGRESO", null), username);
    }
  }

  private void aprobar(FlujoTicket flujo) {
    switch (flujo.getEtapa()) {
      case PLAN_LISTO -> lanzar(flujo, DESARROLLO, Etapa.DESARROLLANDO);
      case REVISAR -> {
        flujo.setIntento(flujo.getIntento() + 1);
        lanzador.lanzar(CIERRE, entradas(flujo, "aprobar"));
        flujo.setEtapa(Etapa.CERRANDO);
      }
      default -> throw new TicketInvalidoException("No hay nada para aprobar");
    }
  }

  private void rechazar(FlujoTicket flujo, String nota) {
    if (nota == null || nota.isBlank()) {
      throw new TicketInvalidoException("Contá por qué lo rechazás: los agentes lo usan para rehacerlo");
    }
    flujo.setNota(nota);
    switch (flujo.getEtapa()) {
      case PLAN_LISTO -> lanzar(flujo, ANALISIS, Etapa.ANALIZANDO);
      // El desarrollo descarta lo anterior (PR y develop) antes de rehacerlo.
      case REVISAR -> lanzar(flujo, DESARROLLO, Etapa.DESARROLLANDO);
      default -> throw new TicketInvalidoException("No hay nada para rechazar");
    }
  }

  private void aManual(FlujoTicket flujo) {
    if (flujo.getEtapa() == Etapa.CERRANDO) {
      throw new TicketInvalidoException("Se está cerrando, esperá a que termine");
    }
    flujo.setIntento(flujo.getIntento() + 1);
    if (tienePendiente(flujo)) {
      descartar(flujo);
    }
    flujo.setModo(Modo.MANUAL);
    flujo.setEtapa(Etapa.MANUAL);
  }

  private void exigirLibre(FlujoTicket flujo) {
    if (OCUPADO.contains(flujo.getEtapa())) {
      throw new TicketInvalidoException("Los agentes están trabajando en este ticket");
    }
  }

  private void lanzar(FlujoTicket flujo, String workflow, Etapa etapa) {
    flujo.setIntento(flujo.getIntento() + 1);
    lanzador.lanzar(workflow, Map.of("ticket", String.valueOf(flujo.getTicketId()),
        "intento", String.valueOf(flujo.getIntento())));
    flujo.setEtapa(etapa);
  }

  /** Quedó un pull request (y quizás algo en develop) que nadie aprobó. */
  private boolean tienePendiente(FlujoTicket flujo) {
    return flujo.getRama() != null && flujo.getEtapa() != Etapa.APROBADO;
  }

  private void descartar(FlujoTicket flujo) {
    lanzador.lanzar(CIERRE, entradas(flujo, "descartar"));
  }

  private Map<String, String> entradas(FlujoTicket flujo, String accion) {
    return Map.of("ticket", String.valueOf(flujo.getTicketId()), "intento", String.valueOf(flujo.getIntento()),
        "accion", accion, "rama", Objects.toString(flujo.getRama(), ""),
        "merge_develop", Objects.toString(flujo.getMergeDevelop(), ""));
  }

  /** Los agentes solo tocan el código del SGO y solo los maneja un admin. */
  private TicketResponse validarAdmin(Long ticketId, String username) {
    TicketResponse ticket = ticketService.obtenerPorId(ticketId);
    if (!usuarioAplicacionService.esAdmin(username, ticket.getProducto())) {
      throw new AccesoDenegadoException("Solo un admin puede manejar los agentes");
    }
    if (ticket.getProducto() != Producto.SGO) {
      throw new TicketInvalidoException("Los agentes solo trabajan sobre tickets de SGO");
    }
    if ("ANULADO".equals(ticket.getEstado())) {
      throw new TicketInvalidoException("El ticket está anulado");
    }
    return ticket;
  }

  private FlujoResponse toResponse(FlujoTicket f) {
    return FlujoResponse.builder()
        .modo(f.getModo()).etapa(f.getEtapa()).intento(f.getIntento()).plan(f.getPlan()).nota(f.getNota())
        .prUrl(f.getPrUrl()).rama(f.getRama()).mergeDevelop(f.getMergeDevelop())
        .tokensEntrada(f.getTokensEntrada()).tokensSalida(f.getTokensSalida())
        .actualizadoEn(f.getActualizadoEn())
        .build();
  }
}
