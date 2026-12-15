package br.dev.automatizador.execucao;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.dev.automatizador.config.NaoEncontrado;

/**
 * Grava o andamento da execução enquanto o robô trabalha. Cada chamada é uma transação curta,
 * para a tela de execuções acompanhar ao vivo.
 */
@Service
public class Registro {

    private final ExecucaoRepository execucoes;
    private final PassoRepository passos;
    private final ItemExecucaoRepository itens;
    private final PrintPassoRepository prints;
    private final Clock relogio;

    public Registro(ExecucaoRepository execucoes, PassoRepository passos, ItemExecucaoRepository itens,
                    PrintPassoRepository prints, Clock relogio) {
        this.execucoes = execucoes;
        this.passos = passos;
        this.itens = itens;
        this.prints = prints;
        this.relogio = relogio;
    }

    public record Carga(long id, Long roboId, br.dev.automatizador.robo.Fluxo fluxo, Map<String, Object> entrada) {
    }

    @Transactional(readOnly = true)
    public Carga carregar(long execucaoId) {
        var e = execucoes.findById(execucaoId).orElseThrow(() -> new NaoEncontrado("Execução não encontrada"));
        return new Carga(e.getId(), e.getRobo().getId(), e.getRobo().getFluxo(), e.getEntrada());
    }

    @Transactional(readOnly = true)
    public boolean cancelada(long execucaoId) {
        return execucoes.findById(execucaoId).map(e -> e.getStatus() == StatusExecucao.CANCELADA).orElse(true);
    }

    @Transactional
    public Passo iniciarPasso(long execucaoId, int ordem, String noId, String tipo, String rotulo, Integer item) {
        var p = new Passo(execucaoId, ordem, noId, tipo, rotulo, item, relogio.instant());
        p.setStatus("RODANDO");
        return passos.save(p);
    }

    @Transactional
    public void concluirPasso(Passo passo, boolean ok, int tentativas, String detalhe, Object saida, byte[] print) {
        var p = passos.findById(passo.getId()).orElseThrow();
        p.setStatus(ok ? Passo.OK : Passo.FALHA);
        p.setTentativas(tentativas);
        p.setDuracaoMs(Duration.between(p.getIniciadoEm(), relogio.instant()).toMillis());
        p.setDetalhe(detalhe == null ? null : detalhe.length() > 1000 ? detalhe.substring(0, 1000) + "…" : detalhe);
        p.setSaida(saida);
        if (print != null) {
            p.setTemPrint(true);
            prints.save(new PrintPasso(p.getId(), print));
        }
        passos.save(p);
    }

    @Transactional
    public void criarItens(long execucaoId, String noId, List<Map.Entry<Integer, Object>> lista) {
        for (var e : lista) {
            var existente = itens.findByExecucaoIdAndNoIdAndIndice(execucaoId, noId, e.getKey());
            if (existente.isEmpty()) {
                itens.save(new ItemExecucao(execucaoId, noId, e.getKey(), e.getValue()));
            }
        }
    }

    @Transactional
    public void concluirItem(long execucaoId, String noId, int indice, boolean ok, String erro, Map<String, Object> resultado) {
        itens.findByExecucaoIdAndNoIdAndIndice(execucaoId, noId, indice).ifPresent(i -> {
            i.setStatus(ok ? ItemExecucao.OK : ItemExecucao.FALHA);
            i.setErro(erro);
            i.setResultado(resultado);
            itens.save(i);
        });
    }

    @Transactional
    public void contadores(long execucaoId, int total, int ok, int falha) {
        execucoes.findById(execucaoId).ifPresent(e -> {
            e.setItensTotal(total);
            e.setItensOk(ok);
            e.setItensFalha(falha);
        });
    }

    @Transactional
    public void finalizar(long execucaoId, StatusExecucao status, String erro) {
        execucoes.findById(execucaoId).ifPresent(e -> {
            if (e.getStatus() != StatusExecucao.CANCELADA) {
                e.setStatus(status);
            }
            e.setErro(erro);
            e.setFinalizadaEm(relogio.instant());
        });
    }
}
