package ar.buildrr.feedback.ticket;

import ar.buildrr.feedback.ticket.entity.Producto;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Abre un issue en el repo del SGO para que arranque el flujo de agentes: al crear un ticket y cuando
 * vuelve de testing. Las respuestas en el ticket se copian al issue para que el analista las lea.
 * Sin FLUJO_GITHUB_TOKEN no hace nada. Un fallo acá no afecta al ticket.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificadorFlujo {

  private static final int MAX_DESCRIPCION = 40_000;

  private final ObjectMapper objectMapper;
  private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

  @Value("${flujo.github.token:}")
  private String token;

  @Value("${flujo.github.repo:412045-Carabelli/sistema-gestion-obras}")
  private String repo;

  @Async
  @TransactionalEventListener
  public void alCrear(TicketCreado ticket) {
    if (token.isBlank() || ticket.producto() != Producto.SGO) return;

    abrirIssue(ticket.id(), "[Ticket " + ticket.id() + "] " + ticket.titulo(),
        cuerpo(ticket.id(), ticket.tipo(), ticket.modulo(), ticket.descripcion()));
  }

  @Async
  @TransactionalEventListener
  public void alDevolver(TicketDevuelto ticket) {
    if (token.isBlank() || ticket.producto() != Producto.SGO) return;

    // El motivo va primero: es lo que el analista no puede pasar por alto.
    String descripcion = "## Volvió de testing\n" + ticket.motivo()
        + "\n\nYa hubo una solución que no alcanzó: revisá qué se hizo antes de proponer otra."
        + "\n\n## Pedido original\n" + (ticket.descripcion() == null ? "" : ticket.descripcion());
    abrirIssue(ticket.id(), "[Ticket " + ticket.id() + "] (volvió de testing) " + ticket.titulo(),
        cuerpo(ticket.id(), ticket.tipo(), ticket.modulo(), descripcion));
  }

  @Async
  @TransactionalEventListener
  public void alComentar(TicketComentado comentario) {
    if (token.isBlank() || comentario.producto() != Producto.SGO) return;

    String texto = textoPlano(comentario.contenido());
    try {
      Integer issue = buscarIssue(comentario.id());
      if (issue == null) {
        log.warn("Flujo: el ticket {} no tiene issue, no se reenvía la respuesta", comentario.id());
        return;
      }
      String json = objectMapper.writeValueAsString(Map.of("body", "<!-- respuesta-ticket -->\n" + texto));
      int estado = http.send(github("/issues/" + issue + "/comments")
          .POST(HttpRequest.BodyPublishers.ofString(json)).build(),
          HttpResponse.BodyHandlers.discarding()).statusCode();
      if (estado != 201) log.warn("Flujo: GitHub respondió {} al comentar el ticket {}", estado, comentario.id());
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    } catch (Exception e) {
      log.warn("Flujo: no se pudo reenviar la respuesta del ticket {}: {}", comentario.id(), e.getMessage());
    }
  }

  /** El issue más nuevo abierto por este notificador para el ticket, o null. */
  private Integer buscarIssue(Long ticketId) throws IOException, InterruptedException {
    HttpResponse<String> respuesta = http.send(github("/issues?labels=ticket&state=all&per_page=100").GET().build(),
        HttpResponse.BodyHandlers.ofString());
    if (respuesta.statusCode() != 200) return null;
    String marca = "<!-- ticket-id: " + ticketId + " -->";
    for (JsonNode issue : objectMapper.readTree(respuesta.body())) {
      if (!issue.has("pull_request") && issue.path("body").asText("").startsWith(marca)) {
        return issue.path("number").asInt();
      }
    }
    return null;
  }

  private HttpRequest.Builder github(String ruta) {
    return HttpRequest.newBuilder(URI.create("https://api.github.com/repos/" + repo + ruta))
        .timeout(Duration.ofSeconds(20))
        .header("Authorization", "Bearer " + token)
        .header("Accept", "application/vnd.github+json");
  }

  /** El editor manda HTML; las capturas van en base64 y los agentes no las pueden ver. */
  private static String textoPlano(String html) {
    String texto = html
        .replaceAll("(?i)<img[^>]*>", " [captura adjunta: los agentes no la pueden ver] ")
        .replaceAll("(?i)<br\\s*/?>|</p>|</li>", "\n")
        .replaceAll("<[^>]*>", "")
        .replace("&nbsp;", " ").replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")
        .trim();
    return texto.length() > MAX_DESCRIPCION ? texto.substring(0, MAX_DESCRIPCION) : texto;
  }

  private String cuerpo(Long id, String tipo, String modulo, String texto) {
    String descripcion = texto == null ? "" : texto;
    if (descripcion.length() > MAX_DESCRIPCION) descripcion = descripcion.substring(0, MAX_DESCRIPCION);
    return "<!-- ticket-id: " + id + " -->\n"
        + "**Ticket #" + id + "** · " + tipo + " · " + modulo + "\n\n" + descripcion;
  }

  private void abrirIssue(Long ticketId, String titulo, String cuerpo) {
    try {
      String json = objectMapper.writeValueAsString(Map.of(
          "title", titulo,
          "body", cuerpo,
          "labels", List.of("ticket")));
      HttpRequest request = github("/issues")
          .POST(HttpRequest.BodyPublishers.ofString(json))
          .build();
      int estado = http.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
      if (estado != 201) log.warn("Flujo: GitHub respondió {} para el ticket {}", estado, ticketId);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    } catch (Exception e) {
      log.warn("Flujo: no se pudo avisar el ticket {}: {}", ticketId, e.getMessage());
    }
  }
}
