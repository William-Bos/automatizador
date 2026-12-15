package br.dev.automatizador.arquivo;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ArquivoRepository extends JpaRepository<Arquivo, Long> {

    interface Resumo {
        Long getId();
        String getNome();
        String getTipo();
        long getTamanho();
        String getOrigem();
        Long getExecucaoId();
        java.time.Instant getCriadoEm();
    }

    @Query("""
            SELECT a.id AS id, a.nome AS nome, a.tipo AS tipo, a.tamanho AS tamanho, a.origem AS origem,
                   a.execucaoId AS execucaoId, a.criadoEm AS criadoEm
            FROM Arquivo a ORDER BY a.criadoEm DESC, a.id DESC
            """)
    List<Resumo> listar();

    @Query("""
            SELECT a.id AS id, a.nome AS nome, a.tipo AS tipo, a.tamanho AS tamanho, a.origem AS origem,
                   a.execucaoId AS execucaoId, a.criadoEm AS criadoEm
            FROM Arquivo a WHERE a.execucaoId = :execucaoId ORDER BY a.id
            """)
    List<Resumo> daExecucao(Long execucaoId);

    Optional<Arquivo> findFirstByNomeIgnoreCaseOrderByCriadoEmDescIdDesc(String nome);
}
