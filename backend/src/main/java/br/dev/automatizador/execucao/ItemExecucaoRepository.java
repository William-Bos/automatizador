package br.dev.automatizador.execucao;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ItemExecucaoRepository extends JpaRepository<ItemExecucao, Long> {

    List<ItemExecucao> findByExecucaoIdOrderByIndiceAsc(Long execucaoId);

    List<ItemExecucao> findByExecucaoIdAndStatusOrderByIndiceAsc(Long execucaoId, String status);

    Optional<ItemExecucao> findByExecucaoIdAndNoIdAndIndice(Long execucaoId, String noId, int indice);
}
