package ar.buildrr.feedback.flujo;

import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ColaFlujoTest {

  private final FlujoTrabajoRepository trabajos = mock(FlujoTrabajoRepository.class);
  private final LanzadorFlujo lanzador = mock(LanzadorFlujo.class);
  private final ColaFlujo cola = new ColaFlujo(trabajos, mock(FlujoTicketRepository.class), lanzador,
      mock(PlatformTransactionManager.class));

  private FlujoTrabajo trabajo(long id, Carril carril, Instant lanzado) {
    return FlujoTrabajo.builder().id(id).ticketId(id).carril(carril).workflow("w" + id).intento(1)
        .lanzadoEn(lanzado).build();
  }

  @Test
  void conUnoEnCursoElSiguienteEspera() {
    when(trabajos.findAllByOrderByIdAsc()).thenReturn(List.of(
        trabajo(1, Carril.AGENTES, Instant.now()), trabajo(2, Carril.AGENTES, null)));
    cola.avanzar();
    verifyNoInteractions(lanzador);
  }

  @Test
  void lanzaElMasViejoDeCadaCarril() {
    when(trabajos.findAllByOrderByIdAsc()).thenReturn(List.of(
        trabajo(1, Carril.AGENTES, null), trabajo(2, Carril.AGENTES, null), trabajo(3, Carril.CIERRE, null)));
    cola.avanzar();
    verify(lanzador).lanzar(eq("w1"), anyMap());
    verify(lanzador).lanzar(eq("w3"), anyMap());
    verify(lanzador, never()).lanzar(eq("w2"), anyMap());
  }
}
