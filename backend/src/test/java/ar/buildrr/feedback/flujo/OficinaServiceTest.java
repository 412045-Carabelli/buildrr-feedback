package ar.buildrr.feedback.flujo;

import ar.buildrr.feedback.flujo.dto.OficinaResponse;
import ar.buildrr.feedback.ticket.TicketService;
import ar.buildrr.feedback.ticket.dto.TicketResponse;
import ar.buildrr.feedback.ticket.entity.Producto;
import ar.buildrr.feedback.ticket.exception.AccesoDenegadoException;
import ar.buildrr.feedback.usuarioaplicacion.UsuarioAplicacionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OficinaServiceTest {

  @Mock FlujoTicketRepository flujos;
  @Mock FlujoTrabajoRepository trabajos;
  @Mock FlujoEventoRepository eventos;
  @Mock TicketService ticketService;
  @Mock UsuarioAplicacionService usuarios;
  @InjectMocks OficinaService service;

  @Test
  void quienNoEsAdminNoVeLaOficina() {
    assertThrows(AccesoDenegadoException.class, () -> service.obtener("pablo"));
  }

  @Test
  void conElCambioEnDevelopTrabajaElTester() {
    when(usuarios.esAdmin("gino", Producto.SGO)).thenReturn(true);
    when(trabajos.findAllByOrderByIdAsc()).thenReturn(List.of(
        FlujoTrabajo.builder().id(1L).ticketId(7L).carril(Carril.AGENTES).lanzadoEn(Instant.now()).build()));
    when(flujos.findAll()).thenReturn(List.of(FlujoTicket.builder()
        .ticketId(7L).modo(Modo.AGENTES_TESTER).etapa(Etapa.DESARROLLANDO).mergeDevelop("abc").build()));
    when(ticketService.listar(eq("gino"), eq(Producto.SGO), anyList(), isNull())).thenReturn(List.of(
        TicketResponse.builder().id(7L).titulo("Botón").estado("EN_PROGRESO").build()));

    OficinaResponse oficina = service.obtener("gino");

    assertEquals(List.of("tester"), oficina.agentes().stream().map(OficinaResponse.Agente::id).toList());
    assertEquals(0, oficina.tickets().get(0).enEspera());
    assertEquals(7, oficina.consumo().dias().size());
  }
}
