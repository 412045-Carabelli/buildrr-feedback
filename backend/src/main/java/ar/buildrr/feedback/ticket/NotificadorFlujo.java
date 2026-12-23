package ar.buildrr.feedback.ticket;

import ar.buildrr.feedback.ticket.entity.Producto;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Abre un issue en el repo del SGO para que arranque el flujo de agentes: al crear un ticket y cuando
 * vuelve de testing.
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
      HttpRequest request = HttpRequest.newBuilder(URI.create("https://api.github.com/repos/" + repo + "/issues"))
          .timeout(Duration.ofSeconds(20))
          .header("Authorization", "Bearer " + token)
          .header("Accept", "application/vnd.github+json")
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
