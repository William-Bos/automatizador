package br.dev.automatizador.robo;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RoboRepository extends JpaRepository<Robo, Long> {

    List<Robo> findAllByOrderByNomeAsc();

    Optional<Robo> findByWebhookToken(String token);

    List<Robo> findByAtivoTrueAndGatilhoAndProximaExecucaoLessThanEqual(Gatilho gatilho, Instant ate);

    List<Robo> findByAtivoTrueAndGatilhoOrderByProximaExecucaoAsc(Gatilho gatilho);
}
