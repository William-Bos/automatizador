package br.dev.automatizador.execucao;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface ExecucaoRepository extends JpaRepository<Execucao, Long> {

    /** Pega a próxima execução da fila sem disputar com outros trabalhadores. */
    @Query(value = """
            SELECT id FROM execucao WHERE status = 'NA_FILA'
            ORDER BY criada_em, id LIMIT 1 FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    Optional<Long> proximaDaFila();

    @Modifying
    @Query("UPDATE Execucao e SET e.status = 'RODANDO', e.iniciadaEm = :agora WHERE e.id = :id")
    void marcarRodando(Long id, Instant agora);

    @Query("""
            SELECT e FROM Execucao e JOIN FETCH e.robo r
            WHERE (:roboId IS NULL OR r.id = :roboId)
              AND (:status IS NULL OR e.status = :status)
            ORDER BY e.criadaEm DESC, e.id DESC
            """)
    List<Execucao> listar(Long roboId, StatusExecucao status, Pageable pagina);

    List<Execucao> findByCriadaEmGreaterThanEqual(Instant desde);

    boolean existsByRoboIdAndStatusIn(Long roboId, List<StatusExecucao> status);

    Optional<Execucao> findFirstByRoboIdOrderByCriadaEmDesc(Long roboId);

    /** Execuções que ficaram "rodando" porque o servidor reiniciou no meio. */
    List<Execucao> findByStatus(StatusExecucao status);

    @Modifying
    @Query("DELETE FROM Execucao e WHERE e.criadaEm < :antes")
    int apagarAntigas(Instant antes);
}
