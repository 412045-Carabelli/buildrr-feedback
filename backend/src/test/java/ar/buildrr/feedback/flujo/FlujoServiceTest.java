package ar.buildrr.feedback.flujo;

import ar.buildrr.feedback.flujo.dto.AccionRequest;
import ar.buildrr.feedback.flujo.dto.ReporteRequest;
import ar.buildrr.feedback.ticket.EstadoCambiado;
import ar.buildrr.feedback.ticket.TicketService;
import ar.buildrr.feedback.ticket.dto.TicketResponse;
import ar.buildrr.feedback.ticket.entity.Producto;
import ar.buildrr.feedback.ticket.exception.AccesoDenegadoException;
import ar.buildrr.feedback.ticket.exception.TicketInvalidoException;
import ar.buildrr.feedback.usuarioaplicacion.UsuarioAplicacionService;
import org.springframework.context.ApplicationEventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FlujoServiceTest {

  @Mock FlujoTicketRepository repository;
  @Mock TicketService ticketService;
  @Mock UsuarioAplicacionService usuarios;
  @Mock LanzadorFlujo lanzador;
  @Mock FlujoTrabajoRepository trabajos;
  @Mock ApplicationEventPublisher eventos;
  @InjectMocks FlujoService service;

  @BeforeEach
  void ticketDeSgo() {
    lenient().when(ticketService.obtenerPorId(1L)).thenReturn(TicketResponse.builder()
        .id(1L).producto(Producto.SGO).estado("EN_PROGRESO").build());
  }

  private void admin() {
    when(usuarios.esAdmin("gino", Producto.SGO)).thenReturn(true);
  }

  private FlujoTicket guardado(Etapa etapa) {
    FlujoTicket flujo = FlujoTicket.builder().ticketId(1L).modo(Modo.AGENTES).etapa(etapa).intento(3).build();
    when(repository.findById(1L)).thenReturn(Optional.of(flujo));
    lenient().when(repository.save(any())).thenAnswer(i -> i.getArgument(0));
    return flujo;
  }

  @Test
  void quienNoEsAdminNoManejaAgentes() {
    assertThrows(AccesoDenegadoException.class,
        () -> service.decidir(1L, new AccionRequest(Accion.AGENTES, null), "pablo"));
    verifyNoInteractions(lanzador);
  }

  @Test
  void aprobarElPlanArrancaElDesarrollo() {
    admin();
    FlujoTicket flujo = guardado(Etapa.PLAN_LISTO);
    when(lanzador.configurado()).thenReturn(true);
    service.decidir(1L, new AccionRequest(Accion.APROBAR, null), "gino");
    assertEquals(Etapa.DESARROLLANDO, flujo.getEtapa());
    assertEquals(4, flujo.getIntento());
    verify(trabajos).save(argThat(t -> "agentes-desarrollo.yml".equals(t.getWorkflow())
        && t.getCarril() == Carril.AGENTES && t.getIntento() == 4));
  }

  @Test
  void rechazarSinMotivoNoHaceNada() {
    admin();
    guardado(Etapa.REVISAR);
    assertThrows(TicketInvalidoException.class,
        () -> service.decidir(1L, new AccionRequest(Accion.RECHAZAR, " "), "gino"));
    verifyNoInteractions(lanzador);
  }

  @Test
  void noSePuedeRelanzarConUnaCorridaEnCurso() {
    admin();
    guardado(Etapa.DESARROLLANDO);
    assertThrows(TicketInvalidoException.class,
        () -> service.decidir(1L, new AccionRequest(Accion.AGENTES, null), "gino"));
    verifyNoInteractions(lanzador);
  }

  @Test
  void elReporteDeUnaCorridaViejaSoloSumaTokens() {
    admin();
    FlujoTicket flujo = guardado(Etapa.ANALIZANDO);
    service.reportar(1L, new ReporteRequest(2, Etapa.PLAN_LISTO, "viejo", null, null, null, 10, 5), "gino");
    assertEquals(Etapa.ANALIZANDO, flujo.getEtapa());
    assertNull(flujo.getPlan());
    assertEquals(10, flujo.getTokensEntrada());
  }

  @Test
  void loYaEnviadoNoSeVuelveAEnviarSinRechazarlo() {
    admin();
    for (Etapa etapa : new Etapa[] {Etapa.PLAN_LISTO, Etapa.PREGUNTAS, Etapa.REVISAR, Etapa.FALLO}) {
      guardado(etapa);
      assertThrows(TicketInvalidoException.class,
          () -> service.decidir(1L, new AccionRequest(Accion.AGENTES_TESTER, null), "gino"));
    }
    verifyNoInteractions(lanzador);
  }

  @Test
  void rechazarUnaCorridaFallidaLaReintenta() {
    admin();
    FlujoTicket flujo = guardado(Etapa.FALLO);
    when(lanzador.configurado()).thenReturn(true);
    service.decidir(1L, new AccionRequest(Accion.RECHAZAR, "reintentar"), "gino");
    assertEquals(Etapa.ANALIZANDO, flujo.getEtapa());
  }

  @Test
  void alCambiarDeEtapaPublicaElAvance() {
    admin();
    guardado(Etapa.DESARROLLANDO);
    service.reportar(1L, new ReporteRequest(3, Etapa.REVISAR, null, null, null, null, 0, 0), "gino");
    verify(eventos).publishEvent(new FlujoAvanzo(1L, null, Etapa.DESARROLLANDO, Etapa.REVISAR));
  }

  @Test
  void unaCorridaQueTerminaSinInformarQuedaFallada() {
    admin();
    FlujoTicket flujo = guardado(Etapa.ANALIZANDO);
    when(trabajos.findById(9L)).thenReturn(Optional.of(
        FlujoTrabajo.builder().id(9L).ticketId(1L).intento(3).carril(Carril.AGENTES).build()));
    service.terminar(1L, 9L, "gino");
    assertEquals(Etapa.FALLO, flujo.getEtapa());
  }

  @Test
  void cerrarElTicketLimpiaElEstadoDelAgente() {
    FlujoTicket flujo = guardado(Etapa.PREGUNTAS);
    service.alCambiarEstado(new EstadoCambiado(1L, "COMPLETADO"));
    assertEquals(Etapa.MANUAL, flujo.getEtapa());
  }
}
