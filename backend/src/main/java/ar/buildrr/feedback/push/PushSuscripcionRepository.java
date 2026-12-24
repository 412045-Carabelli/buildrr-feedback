package ar.buildrr.feedback.push;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PushSuscripcionRepository extends JpaRepository<PushSuscripcion, Long> {

  Optional<PushSuscripcion> findByEndpoint(String endpoint);
}
