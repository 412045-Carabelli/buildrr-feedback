package ar.buildrr.feedback.flujo;

import ar.buildrr.feedback.flujo.dto.EventoRequest;
import ar.buildrr.feedback.flujo.dto.OficinaResponse;
import ar.buildrr.feedback.ticket.TicketService;
import ar.buildrr.feedback.ticket.dto.TicketResponse;
import ar.buildrr.feedback.ticket.entity.Producto;
import ar.buildrr.feedback.ticket.exception.AccesoDenegadoException;
import ar.buildrr.feedback.usuarioaplicacion.UsuarioAplicacionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Arma lo que muestra la oficina a partir de la cola, los tickets y lo que informan los agentes. */
@Service
@RequiredArgsConstructor
@Transactional
public class OficinaService {

  private static final ZoneId ZONA = ZoneId.of("America/Argentina/Buenos_Aires");
  /** Un "inicio" sin "fin" más viejo que esto es una corrida que murió. */
  private static final Duration COMERCIAL_VENCE = Duration.ofHours(1);

  private final FlujoTicketRepository flujos;
  private final FlujoTrabajoRepository trabajos;
  private final FlujoEventoRepository eventos;
  private final TicketService ticketService;
  private final UsuarioAplicacionService usuarioAplicacionService;

  @Transactional(readOnly = true)
  public OficinaResponse obtener(String username) {
    validarAdmin(username);
    List<FlujoTrabajo> cola = trabajos.findAllByOrderByIdAsc();
    Map<Long, FlujoTicket> porTicket = flujos.findAll().stream()
        .collect(Collectors.toMap(FlujoTicket::getTicketId, Function.identity()));

    List<OficinaResponse.Ticket> tickets = ticketService
        .listar(username, Producto.SGO, List.of("NUEVO", "EN_PROGRESO", "TESTING"), null).stream()
        .filter(t -> visible(t, porTicket.get(t.getId())))
        .map(t -> aTicket(t, porTicket.get(t.getId()), cola))
        .toList();

    return new OficinaResponse(agentes(cola, porTicket), tickets, consumo());
  }

  public void registrar(EventoRequest request, String username) {
    validarAdmin(username);
    eventos.save(FlujoEvento.builder()
        .agente(request.agente()).evento(request.evento()).tarea(request.tarea())
        .tokensEntrada(request.tokensEntrada()).tokensSalida(request.tokensSalida())
        .uso5h(request.uso5h()).uso7d(request.uso7d())
        .creadoEn(Instant.now())
        .build());
  }

  /** En testing solo interesa lo que todavía tiene algo que ver con los agentes. */
  private boolean visible(TicketResponse ticket, FlujoTicket flujo) {
    return !"TESTING".equals(ticket.getEstado())
        || (flujo != null && flujo.getEtapa() != Etapa.APROBADO && flujo.getEtapa() != Etapa.MANUAL);
  }

  private OficinaResponse.Ticket aTicket(TicketResponse ticket, FlujoTicket flujo, List<FlujoTrabajo> cola) {
    Integer enEspera = null;
    for (int i = cola.size() - 1; i >= 0; i--) {
      FlujoTrabajo propio = cola.get(i);
      if (!propio.getTicketId().equals(ticket.getId())) continue;
      enEspera = propio.getLanzadoEn() != null ? 0
          : (int) cola.subList(0, i).stream().filter(t -> t.getCarril() == propio.getCarril()).count();
      break;
    }
    return new OficinaResponse.Ticket(ticket.getId(), ticket.getTitulo(),
        flujo == null ? null : flujo.getModo(), flujo == null ? null : flujo.getEtapa(),
        enEspera, flujo == null ? null : flujo.getPrUrl());
  }

  /** Quién trabaja sale de las corridas lanzadas: la etapa dice qué parte del equipo está ocupada. */
  private List<OficinaResponse.Agente> agentes(List<FlujoTrabajo> cola, Map<Long, FlujoTicket> porTicket) {
    Map<String, OficinaResponse.Agente> ocupados = new LinkedHashMap<>();
    for (FlujoTrabajo trabajo : cola) {
      if (trabajo.getLanzadoEn() == null) continue;
      Long id = trabajo.getTicketId();
      FlujoTicket flujo = porTicket.get(id);
      for (String agente : quienes(trabajo, flujo)) {
        ocupados.put(agente, new OficinaResponse.Agente(agente, id, null));
      }
    }
    eventos.findFirstByAgenteAndEventoNotOrderByIdDesc("comercial", "consumo")
        .filter(e -> "inicio".equals(e.getEvento()))
        .filter(e -> e.getCreadoEn().isAfter(Instant.now().minus(COMERCIAL_VENCE)))
        .ifPresent(e -> ocupados.put("comercial", new OficinaResponse.Agente("comercial", null, e.getTarea())));
    return List.copyOf(ocupados.values());
  }

  private List<String> quienes(FlujoTrabajo trabajo, FlujoTicket flujo) {
    if (trabajo.getCarril() == Carril.CIERRE) return List.of("devops");
    if (flujo == null) return List.of();
    if (flujo.getEtapa() == Etapa.ANALIZANDO) return List.of("analista", "experto");
    if (flujo.getEtapa() != Etapa.DESARROLLANDO) return List.of();
    // Con el cambio ya en develop, lo que falta es la prueba.
    return flujo.getMergeDevelop() != null ? List.of("tester") : List.of("desarrollo");
  }

  private OficinaResponse.Consumo consumo() {
    LocalDate hoy = LocalDate.now(ZONA);
    LocalDate primero = hoy.minusDays(6);
    Map<LocalDate, Long> porDia = new TreeMap<>();
    for (LocalDate d = primero; !d.isAfter(hoy); d = d.plusDays(1)) {
      porDia.put(d, 0L);
    }
    for (FlujoEvento e : eventos.findByCreadoEnAfter(primero.atStartOfDay(ZONA).toInstant())) {
      porDia.merge(e.getCreadoEn().atZone(ZONA).toLocalDate(), e.getTokensEntrada() + e.getTokensSalida(), Long::sum);
    }
    FlujoEvento ultimo = eventos.findFirstByUso5hIsNotNullOrderByIdDesc().orElse(null);
    return new OficinaResponse.Consumo(
        porDia.entrySet().stream().map(d -> new OficinaResponse.Dia(d.getKey(), d.getValue())).toList(),
        ultimo == null ? null : ultimo.getUso5h(),
        ultimo == null ? null : ultimo.getUso7d());
  }

  private void validarAdmin(String username) {
    if (!usuarioAplicacionService.esAdmin(username, Producto.SGO)) {
      throw new AccesoDenegadoException("Solo un admin puede ver la oficina");
    }
  }
}
