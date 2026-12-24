package ar.buildrr.feedback.flujo;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface FlujoEventoRepository extends JpaRepository<FlujoEvento, Long> {
  List<FlujoEvento> findByCreadoEnAfter(Instant desde);

  Optional<FlujoEvento> findFirstByAgenteAndEventoNotOrderByIdDesc(String agente, String evento);

  Optional<FlujoEvento> findFirstByUso5hIsNotNullOrderByIdDesc();
}
