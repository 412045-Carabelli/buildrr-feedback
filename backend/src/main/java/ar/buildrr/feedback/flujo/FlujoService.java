package ar.buildrr.feedback.flujo;

import ar.buildrr.feedback.flujo.dto.AccionRequest;
import ar.buildrr.feedback.flujo.dto.EstadoFlujoResponse;
import ar.buildrr.feedback.flujo.dto.FlujoResponse;
import ar.buildrr.feedback.flujo.dto.ReporteRequest;
import ar.buildrr.feedback.ticket.EstadoCambiado;
import ar.buildrr.feedback.ticket.TicketService;
import ar.buildrr.feedback.ticket.dto.CambiarEstadoRequest;
import ar.buildrr.feedback.ticket.dto.ComentarioRequest;
import ar.buildrr.feedback.ticket.dto.TicketResponse;
import ar.buildrr.feedback.ticket.entity.Producto;
import ar.buildrr.feedback.ticket.exception.AccesoDenegadoException;
import ar.buildrr.feedback.ticket.exception.TicketInvalidoException;
import ar.buildrr.feedback.usuarioaplicacion.UsuarioAplicacionService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.HtmlUtils;

import java.util.List;
import java.util.Set;

/**
 * Decide qué hacen los agentes con un ticket según lo que elige un admin y lo que informan las corridas.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class FlujoService {

  private static final String ANALISIS = "agentes-analisis.yml";
  private static final String DESARROLLO = "agentes-desarrollo.yml";
  private static final String CIERRE = "agentes-cierre.yml";
  private final FlujoTicketRepository repository;
  private final TicketService ticketService;
  private final UsuarioAplicacionService usuarioAplicacionService;
  private final LanzadorFlujo lanzador;
  private final FlujoTrabajoRepository trabajos;
  private final ApplicationEventPublisher eventos;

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
      case RESPONDER -> responder(flujo, request.nota(), username);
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
      Etapa anterior = flujo.getEtapa();
      flujo.setEtapa(reporte.etapa());
      if (anterior != reporte.etapa()) {
        eventos.publishEvent(new FlujoAvanzo(ticketId, ticket.getTitulo(), anterior, reporte.etapa()));
      }
      if (reporte.plan() != null) flujo.setPlan(reporte.plan());
      if (reporte.prUrl() != null) flujo.setPrUrl(reporte.prUrl());
      if (reporte.rama() != null) flujo.setRama(reporte.rama());
      if (reporte.mergeDevelop() != null) flujo.setMergeDevelop(reporte.mergeDevelop());
      if (reporte.etapa() == Etapa.APROBADO && "EN_PROGRESO".equals(ticket.getEstado())) {
        ticketService.cambiarEstado(ticketId, new CambiarEstadoRequest("TESTING",
            "Ya está en la versión principal; se puede probar cuando se despliegue."), username);
      }
    }
    return toResponse(repository.save(flujo));
  }

  /** En qué está cada ticket que el usuario administra. */
  @Transactional(readOnly = true)
  public List<EstadoFlujoResponse> estados(String username) {
    if (!usuarioAplicacionService.esAdmin(username, Producto.SGO)) {
      return List.of();
    }
    return repository.findAll().stream()
        .map(f -> new EstadoFlujoResponse(f.getTicketId(), f.getEtapa()))
        .toList();
  }

  /** La corrida terminó (bien o mal): se libera su lugar y arranca la siguiente. */
  public void terminar(Long ticketId, Long trabajoId, String username) {
    // Sin validarAdmin: también hay que liberar el lugar si el ticket se anuló mientras corría.
    TicketResponse ticket = ticketService.obtenerPorId(ticketId);
    if (!usuarioAplicacionService.esAdmin(username, ticket.getProducto())) {
      throw new AccesoDenegadoException("Solo un admin puede manejar los agentes");
    }
    trabajos.findById(trabajoId)
        .filter(t -> t.getTicketId().equals(ticketId))
        .ifPresent(t -> {
          cerrarSinReporte(t, ticket);
          trabajos.delete(t);
          eventos.publishEvent(new ColaCambio());
        });
  }

  /** Si la corrida no llegó a informar cómo terminó, el ticket no puede quedar "en curso" para siempre. */
  private void cerrarSinReporte(FlujoTrabajo trabajo, TicketResponse ticket) {
    repository.findById(trabajo.getTicketId())
        .filter(f -> f.getIntento() == trabajo.getIntento())
        .ifPresent(f -> {
          Etapa anterior = f.getEtapa();
          Etapa nueva = switch (anterior) {
            case ANALIZANDO, DESARROLLANDO -> Etapa.FALLO;
            // No se sabe si llegó a mergear: queda para revisarlo y volver a aprobar.
            case CERRANDO -> Etapa.REVISAR;
            default -> anterior;
          };
          if (nueva != anterior) {
            f.setEtapa(nueva);
            repository.save(f);
            eventos.publishEvent(new FlujoAvanzo(f.getTicketId(), ticket.getTitulo(), anterior, nueva));
          }
        });
  }

  /**
   * Un ticket que pasó a testing o se cerró ya no espera nada de los agentes. Si hay un pull request sin
   * aprobar se deja como está, para no descartar trabajo sin que alguien lo decida.
   */
  @EventListener
  public void alCambiarEstado(EstadoCambiado cambio) {
    if (!Set.of("TESTING", "COMPLETADO", "ANULADO").contains(cambio.estado())) return;
    repository.findById(cambio.ticketId())
        .filter(f -> !Set.of(Etapa.MANUAL, Etapa.APROBADO, Etapa.CERRANDO).contains(f.getEtapa()))
        .filter(f -> f.getRama() == null)
        .ifPresent(f -> {
          aManual(f);
          repository.save(f);
        });
  }

  private void analizar(FlujoTicket flujo, TicketResponse ticket, Modo modo, String username) {
    // Un envío por vez: se vuelve a mandar rechazando. Solo se asigna de cero lo que está en manual
    // o lo aprobado que volvió de testing.
    boolean volvioDeTesting = flujo.getEtapa() == Etapa.APROBADO && "EN_PROGRESO".equals(ticket.getEstado());
    if (flujo.getEtapa() != Etapa.MANUAL && !volvioDeTesting) {
      throw new TicketInvalidoException("Este ticket ya se envió a los agentes: para rehacerlo, rechazalo");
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
        encolar(flujo, CIERRE, "aprobar");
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
      // Una corrida que falló se reintenta desde donde quedó.
      case FALLO -> {
        if (flujo.getPlan() == null) lanzar(flujo, ANALISIS, Etapa.ANALIZANDO);
        else lanzar(flujo, DESARROLLO, Etapa.DESARROLLANDO);
      }
      default -> throw new TicketInvalidoException("No hay nada para rechazar");
    }
  }

  /** La respuesta queda como comentario interno y vuelve a la cola para analizar. */
  private void responder(FlujoTicket flujo, String texto, String username) {
    if (flujo.getEtapa() != Etapa.PREGUNTAS) {
      throw new TicketInvalidoException("No hay preguntas para responder");
    }
    if (texto == null || texto.isBlank()) {
      throw new TicketInvalidoException("Escribí la respuesta");
    }
    ticketService.comentar(flujo.getTicketId(),
        new ComentarioRequest(HtmlUtils.htmlEscape(texto, "UTF-8")), username, true);
    lanzar(flujo, ANALISIS, Etapa.ANALIZANDO);
  }

  private void aManual(FlujoTicket flujo) {
    if (flujo.getEtapa() == Etapa.CERRANDO) {
      throw new TicketInvalidoException("Se está cerrando, esperá a que termine");
    }
    flujo.setIntento(flujo.getIntento() + 1);
    // Lo que esperaba turno ya no corre. Los descartes pendientes sí.
    trabajos.findAllByOrderByIdAsc().stream()
        .filter(t -> t.getTicketId().equals(flujo.getTicketId()))
        .filter(t -> t.getCarril() == Carril.AGENTES && t.getLanzadoEn() == null)
        .forEach(trabajos::delete);
    if (tienePendiente(flujo)) {
      descartar(flujo);
    }
    flujo.setModo(Modo.MANUAL);
    flujo.setEtapa(Etapa.MANUAL);
  }

  /** Quedó un pull request (y quizás algo en develop) que nadie aprobó. */
  private boolean tienePendiente(FlujoTicket flujo) {
    return flujo.getRama() != null && flujo.getEtapa() != Etapa.APROBADO;
  }

  private void descartar(FlujoTicket flujo) {
    encolar(flujo, CIERRE, "descartar");
  }

  private void lanzar(FlujoTicket flujo, String workflow, Etapa etapa) {
    flujo.setIntento(flujo.getIntento() + 1);
    encolar(flujo, workflow, null);
    flujo.setEtapa(etapa);
  }

  private void encolar(FlujoTicket flujo, String workflow, String accion) {
    if (!lanzador.configurado()) {
      throw new TicketInvalidoException("Los agentes están apagados: falta FLUJO_GITHUB_TOKEN");
    }
    // Se guarda antes de encolar: el trabajo referencia al mismo ticket y sale después del commit.
    trabajos.save(FlujoTrabajo.builder()
        .ticketId(flujo.getTicketId())
        .carril(CIERRE.equals(workflow) ? Carril.CIERRE : Carril.AGENTES)
        .workflow(workflow)
        .intento(flujo.getIntento())
        .accion(accion)
        .rama(flujo.getRama())
        .mergeDevelop(flujo.getMergeDevelop())
        .build());
    eventos.publishEvent(new ColaCambio());
  }

  /** Cuántos trabajos hay antes que el de este ticket; null si no tiene ninguno. */
  private Integer enEspera(Long ticketId) {
    List<FlujoTrabajo> cola = trabajos.findAllByOrderByIdAsc();
    for (int i = cola.size() - 1; i >= 0; i--) {
      FlujoTrabajo propio = cola.get(i);
      if (!propio.getTicketId().equals(ticketId)) continue;
      return propio.getLanzadoEn() != null ? 0
          : (int) cola.subList(0, i).stream().filter(t -> t.getCarril() == propio.getCarril()).count();
    }
    return null;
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
        .enEspera(enEspera(f.getTicketId()))
        .build();
  }
}
