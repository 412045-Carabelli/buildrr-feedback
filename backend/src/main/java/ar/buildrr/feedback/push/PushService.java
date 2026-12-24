package ar.buildrr.feedback.push;

import ar.buildrr.feedback.push.dto.SuscripcionRequest;
import ar.buildrr.feedback.ticket.entity.Producto;
import ar.buildrr.feedback.ticket.exception.AccesoDenegadoException;
import ar.buildrr.feedback.usuarioaplicacion.UsuarioAplicacionService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;

/** Manda avisos a los equipos de los admins. Si algo falla se registra y se sigue: un aviso no frena nada. */
@Slf4j
@Service
@RequiredArgsConstructor
public class PushService {

  private static final String CONTACTO = "https://soporte.buildrr.cloud";

  private final PushClaveRepository claves;
  private final PushSuscripcionRepository suscripciones;
  private final UsuarioAplicacionService usuarioAplicacionService;
  private final ObjectMapper objectMapper;
  private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

  public String clavePublica(String username) {
    validarAdmin(username);
    return clave().getPublica();
  }

  public void suscribir(SuscripcionRequest request, String username) {
    validarAdmin(username);
    PushSuscripcion suscripcion = suscripciones.findByEndpoint(request.endpoint())
        .orElseGet(() -> PushSuscripcion.builder().endpoint(request.endpoint()).build());
    suscripcion.setUsername(username);
    suscripcion.setP256dh(request.p256dh());
    suscripcion.setAuth(request.auth());
    suscripciones.save(suscripcion);
  }

  /** @param url ruta de la app que se abre al tocar el aviso */
  public void avisarAdmins(String titulo, String texto, String url) {
    String mensaje = mensaje(titulo, texto, url);
    for (PushSuscripcion s : suscripciones.findAll()) {
      if (!usuarioAplicacionService.esAdmin(s.getUsername(), Producto.SGO)) continue;
      try {
        enviar(s, mensaje);
      } catch (GeneralSecurityException | IllegalArgumentException e) {
        log.warn("Push: no se pudo preparar el aviso para {}: {}", s.getUsername(), e.getMessage());
      }
    }
  }

  private void enviar(PushSuscripcion s, String mensaje) throws GeneralSecurityException {
    PushClave clave = clave();
    URI destino = URI.create(s.getEndpoint());
    byte[] sal = new byte[16];
    new SecureRandom().nextBytes(sal);
    KeyPair efimero = WebPushCripto.generarPar();
    byte[] cuerpo = WebPushCripto.cifrar(mensaje.getBytes(StandardCharsets.UTF_8),
        WebPushCripto.decodificar(s.getP256dh()), WebPushCripto.decodificar(s.getAuth()), efimero, sal);
    String vence = String.valueOf(Instant.now().plus(Duration.ofHours(12)).getEpochSecond());

    HttpRequest request = HttpRequest.newBuilder(destino)
        .timeout(Duration.ofSeconds(20))
        .header("Authorization", WebPushCripto.vapid(destino.getScheme() + "://" + destino.getAuthority(),
            CONTACTO, vence, clave.getPublica(),
            WebPushCripto.privada(WebPushCripto.decodificar(clave.getPrivada()))))
        .header("Content-Encoding", "aes128gcm")
        .header("TTL", "86400")
        .header("Urgency", "high")
        .POST(HttpRequest.BodyPublishers.ofByteArray(cuerpo))
        .build();

    // Sin esperar la respuesta: el que informa el fin del desarrollo no tiene que quedarse colgado.
    http.sendAsync(request, HttpResponse.BodyHandlers.discarding()).whenComplete((respuesta, error) -> {
      if (error != null) {
        log.warn("Push: no se pudo enviar: {}", error.getMessage());
      } else if (respuesta.statusCode() == 404 || respuesta.statusCode() == 410) {
        suscripciones.deleteById(s.getId()); // el equipo ya no está suscripto
      } else if (respuesta.statusCode() >= 300) {
        log.warn("Push: el servicio respondió {}", respuesta.statusCode());
      }
    });
  }

  /** La primera vez genera el par y lo guarda: si cambiara, habría que volver a suscribir cada equipo. */
  private synchronized PushClave clave() {
    return claves.findById(1).orElseGet(() -> {
      try {
        KeyPair par = WebPushCripto.generarPar();
        return claves.save(PushClave.builder().id(1)
            .publica(WebPushCripto.codificar(WebPushCripto.bytesPublica(par.getPublic())))
            .privada(WebPushCripto.codificar(WebPushCripto.bytesPrivada(par.getPrivate())))
            .build());
      } catch (GeneralSecurityException e) {
        throw new IllegalStateException("No se pudieron generar las claves de push", e);
      }
    });
  }

  /** El formato que entiende el service worker de Angular. */
  private String mensaje(String titulo, String texto, String url) {
    try {
      return objectMapper.writeValueAsString(Map.of("notification", Map.of(
          "title", titulo,
          "body", texto,
          "icon", "pwa/icon-192.png",
          "data", Map.of("onActionClick", Map.of("default",
              Map.of("operation", "navigateLastFocusedOrOpen", "url", url))))));
    } catch (JsonProcessingException e) {
      throw new IllegalStateException(e);
    }
  }

  private void validarAdmin(String username) {
    if (!usuarioAplicacionService.esAdmin(username, Producto.SGO)) {
      throw new AccesoDenegadoException("Solo un admin recibe avisos de los agentes");
    }
  }
}
