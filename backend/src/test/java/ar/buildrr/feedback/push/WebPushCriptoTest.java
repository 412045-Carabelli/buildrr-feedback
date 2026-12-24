package ar.buildrr.feedback.push;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;

import static ar.buildrr.feedback.push.WebPushCripto.codificar;
import static ar.buildrr.feedback.push.WebPushCripto.decodificar;
import static org.junit.jupiter.api.Assertions.assertEquals;

class WebPushCriptoTest {

  /** Ejemplo del apéndice A de la RFC 8291. */
  @Test
  void cifraIgualQueElEjemploDeLaNorma() throws Exception {
    KeyPair emisor = new KeyPair(
        WebPushCripto.publica(decodificar(
            "BP4z9KsN6nGRTbVYI_c7VJSPQTBtkgcy27mlmlMoZIIgDll6e3vCYLocInmYWAmS6TlzAC8wEqKK6PBru3jl7A8")),
        WebPushCripto.privada(decodificar("yfWPiYE-n46HLnH0KqZOF1fJJU3MYrct3AELtAQ-oRw")));

    byte[] cuerpo = WebPushCripto.cifrar(
        "When I grow up, I want to be a watermelon".getBytes(StandardCharsets.UTF_8),
        decodificar("BCVxsr7N_eNgVRqvHtD0zTZsEc6-VV-JvLexhqUzORcxaOzi6-AYWXvTBHm4bjyPjs7Vd8pZGH6SRpkNtoIAiw4"),
        decodificar("BTBZMqHH6r4Tts7J_aSIgg"), emisor, decodificar("DGv6ra1nlYgDCS1FRnbzlw"));

    assertEquals("DGv6ra1nlYgDCS1FRnbzlwAAEABBBP4z9KsN6nGRTbVYI_c7VJSPQTBtkgcy27mlmlMoZIIgDll6e3vCYLocInmY"
        + "WAmS6TlzAC8wEqKK6PBru3jl7A_yl95bQpu6cVPTpK4Mqgkf1CXztLVBSt2Ks3oZwbuwXPXLWyouBWLVWGNWQexSgSxsj_Qulcy4a-fN",
        codificar(cuerpo));
  }
}
