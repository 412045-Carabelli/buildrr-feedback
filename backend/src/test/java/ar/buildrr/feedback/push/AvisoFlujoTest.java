package ar.buildrr.feedback.push;

import ar.buildrr.feedback.flujo.Etapa;
import ar.buildrr.feedback.flujo.FlujoAvanzo;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AvisoFlujoTest {

  private static String titulo(Etapa anterior, Etapa etapa) {
    return AvisoFlujo.titulo(new FlujoAvanzo(1L, "x", anterior, etapa));
  }

  @Test
  void unMergeFallidoNoSeAnunciaComoDesarrolloListo() {
    assertEquals("Desarrollo listo para revisar", titulo(Etapa.DESARROLLANDO, Etapa.REVISAR));
    assertEquals("No se pudo mergear a main", titulo(Etapa.CERRANDO, Etapa.REVISAR));
  }

  @Test
  void loQueNoEsElFinDeUnPasoNoAvisa() {
    assertNull(titulo(Etapa.ANALIZANDO, Etapa.DESARROLLANDO));
  }
}
