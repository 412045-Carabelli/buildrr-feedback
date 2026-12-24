package ar.buildrr.feedback.flujo;

import ar.buildrr.feedback.ticket.exception.TicketInvalidoException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

/** Arranca los flujos de GitHub Actions de este repositorio. */
@Component
@RequiredArgsConstructor
public class LanzadorFlujo {

  private final ObjectMapper objectMapper;
  private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

  @Value("${flujo.github.token:}")
  private String token;

  @Value("${flujo.github.repo:412045-Carabelli/buildrr-feedback}")
  private String repo;

  public boolean configurado() {
    return !token.isBlank();
  }

  /**
   * @param flujo nombre del archivo en .github/workflows
   * @param inputs entradas del workflow_dispatch
   */
  public void lanzar(String flujo, Map<String, String> inputs) {
    if (token.isBlank()) {
      throw new TicketInvalidoException("Los agentes están apagados: falta FLUJO_GITHUB_TOKEN");
    }
    try {
      String json = objectMapper.writeValueAsString(Map.of("ref", "main", "inputs", inputs));
      HttpRequest request = HttpRequest.newBuilder(URI.create(
              "https://api.github.com/repos/" + repo + "/actions/workflows/" + flujo + "/dispatches"))
          .timeout(Duration.ofSeconds(20))
          .header("Authorization", "Bearer " + token)
          .header("Accept", "application/vnd.github+json")
          .POST(HttpRequest.BodyPublishers.ofString(json))
          .build();
      int estado = http.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
      if (estado != 204 && estado != 200) {
        throw new TicketInvalidoException("GitHub no arrancó los agentes (respuesta " + estado + ")");
      }
    } catch (IOException e) {
      throw new TicketInvalidoException("No se pudo conectar con GitHub para arrancar los agentes");
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new TicketInvalidoException("Se interrumpió el arranque de los agentes");
    }
  }
}
