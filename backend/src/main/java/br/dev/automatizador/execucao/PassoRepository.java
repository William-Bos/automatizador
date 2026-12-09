package br.dev.automatizador.execucao;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PassoRepository extends JpaRepository<Passo, Long> {

    List<Passo> findByExecucaoIdOrderByOrdemAsc(Long execucaoId);

    List<Passo> findByExecucaoIdAndOrdemGreaterThanOrderByOrdemAsc(Long execucaoId, int ordem);
}
