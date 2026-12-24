package ar.buildrr.feedback.flujo;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FlujoTrabajoRepository extends JpaRepository<FlujoTrabajo, Long> {
  /** El id es el orden de llegada. */
  List<FlujoTrabajo> findAllByOrderByIdAsc();
}
