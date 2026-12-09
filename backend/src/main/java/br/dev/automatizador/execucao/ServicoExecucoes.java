package br.dev.automatizador.execucao;

import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.dev.automatizador.config.NaoEncontrado;
import br.dev.automatizador.config.RegraNegocio;
import br.dev.automatizador.motor.Motor;
import br.dev.automatizador.robo.Robo;
import br.dev.automatizador.robo.RoboRepository;

@Service
public class ServicoExecucoes {

    private final ExecucaoRepository execucoes;
    private final ItemExecucaoRepository itens;
    private final RoboRepository robos;
    private final Clock relogio;

    public ServicoExecucoes(ExecucaoRepository execucoes, ItemExecucaoRepository itens, RoboRepository robos, Clock relogio) {
        this.execucoes = execucoes;
        this.itens = itens;
        this.robos = robos;
        this.relogio = relogio;
    }

    @Transactional
    public Execucao enfileirar(Long roboId, OrigemExecucao origem, Map<String, Object> entrada) {
        var robo = robos.findById(roboId).orElseThrow(() -> new NaoEncontrado("Robô não encontrado"));
        return enfileirar(robo, origem, entrada);
    }

    @Transactional
    public Execucao enfileirar(Robo robo, OrigemExecucao origem, Map<String, Object> entrada) {
        if (!robo.isAtivo() && origem != OrigemExecucao.TESTE && origem != OrigemExecucao.MANUAL && origem != OrigemExecucao.REPROCESSO) {
            throw new RegraNegocio("O robô \"" + robo.getNome() + "\" está pausado");
        }
        return execucoes.save(new Execucao(robo, origem, entrada == null ? new HashMap<>() : new HashMap<>(entrada), relogio.instant()));
    }

    @Transactional(readOnly = true)
    public List<Execucao> listar(Long roboId, StatusExecucao status, int limite) {
        var lista = execucoes.listar(roboId, status, PageRequest.of(0, Math.max(1, Math.min(200, limite))));
        lista.forEach(e -> e.getRobo().getNome());
        return lista;
    }

    @Transactional(readOnly = true)
    public Execucao buscar(Long id) {
        var e = execucoes.findById(id).orElseThrow(() -> new NaoEncontrado("Execução não encontrada"));
        e.getRobo().getNome();
        return e;
    }

    @Transactional
    public Execucao cancelar(Long id) {
        var e = buscar(id);
        if (e.getStatus().terminada()) {
            throw new RegraNegocio("Essa execução já terminou");
        }
        e.setStatus(StatusExecucao.CANCELADA);
        if (e.getIniciadaEm() == null) {
            e.setFinalizadaEm(relogio.instant());
            e.setErro("Cancelada antes de começar");
        }
        return e;
    }

    /**
     * Roda de novo só os itens que falharam. Se a pessoa corrigiu algum dado (ex.: CPF digitado errado),
     * usa o dado corrigido.
     */
    @Transactional
    public Execucao reprocessar(Long id, Map<Long, Map<String, Object>> correcoes) {
        var original = buscar(id);
        if (!original.getStatus().terminada()) {
            throw new RegraNegocio("Espere a execução terminar para reprocessar");
        }
        var falhas = itens.findByExecucaoIdAndStatusOrderByIndiceAsc(id, ItemExecucao.FALHA);
        var entrada = new LinkedHashMap<String, Object>(original.getEntrada());
        entrada.remove(Motor.CHAVE_REPROCESSAR);
        if (!falhas.isEmpty()) {
            var porBloco = new LinkedHashMap<String, List<Map<String, Object>>>();
            for (var item : falhas) {
                Object dados = item.getDados();
                if (correcoes != null && correcoes.containsKey(item.getId())) {
                    dados = correcoes.get(item.getId());
                }
                var registro = new HashMap<String, Object>();
                registro.put("indice", item.getIndice());
                registro.put("dados", dados);
                porBloco.computeIfAbsent(item.getNoId(), k -> new ArrayList<>()).add(registro);
            }
            entrada.put(Motor.CHAVE_REPROCESSAR, porBloco);
        } else if (original.getStatus() == StatusExecucao.SUCESSO) {
            throw new RegraNegocio("Essa execução não teve falhas");
        }
        var nova = enfileirar(original.getRobo(), OrigemExecucao.REPROCESSO, entrada);
        nova.setExecucaoOrigemId(original.getId());
        return nova;
    }

    @Transactional(readOnly = true)
    public List<ItemExecucao> itens(Long execucaoId) {
        return itens.findByExecucaoIdOrderByIndiceAsc(execucaoId);
    }
}
