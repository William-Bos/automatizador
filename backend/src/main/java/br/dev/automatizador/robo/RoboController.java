package br.dev.automatizador.robo;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.dev.automatizador.execucao.ExecucaoRepository;
import br.dev.automatizador.execucao.OrigemExecucao;
import br.dev.automatizador.execucao.ServicoExecucoes;
import br.dev.automatizador.motor.DefinicaoBloco;
import br.dev.automatizador.motor.Motor;

@RestController
@RequestMapping("/api")
public class RoboController {

    private final ServicoRobos servico;
    private final ServicoExecucoes execucoes;
    private final ExecucaoRepository repositorioExecucoes;
    private final Motor motor;

    public RoboController(ServicoRobos servico, ServicoExecucoes execucoes, ExecucaoRepository repositorioExecucoes, Motor motor) {
        this.servico = servico;
        this.execucoes = execucoes;
        this.repositorioExecucoes = repositorioExecucoes;
        this.motor = motor;
    }

    public record UltimaExecucao(Long id, String status, Instant criadaEm, int itensOk, int itensFalha) {
    }

    public record RoboResumo(Long id, String nome, String descricao, boolean ativo, String gatilho, String agendaCron,
                             Instant proximaExecucao, int blocos, UltimaExecucao ultimaExecucao, Instant atualizadoEm) {
    }

    public record RoboDetalhe(Long id, String nome, String descricao, boolean ativo, String gatilho, String agendaCron,
                              Instant proximaExecucao, String webhookToken, int minutosPorItem, Fluxo fluxo,
                              Instant atualizadoEm) {
        public static RoboDetalhe de(Robo r) {
            return new RoboDetalhe(r.getId(), r.getNome(), r.getDescricao(), r.isAtivo(), r.getGatilho().name(),
                    r.getAgendaCron(), r.getProximaExecucao(), r.getWebhookToken(), r.getMinutosPorItem(), r.getFluxo(),
                    r.getAtualizadoEm());
        }
    }

    @GetMapping("/blocos")
    public List<DefinicaoBloco> blocos() {
        return motor.catalogo();
    }

    @GetMapping("/robos")
    public List<RoboResumo> listar() {
        return servico.listar().stream().map(r -> {
            var ultima = repositorioExecucoes.findFirstByRoboIdOrderByCriadaEmDesc(r.getId())
                    .map(e -> new UltimaExecucao(e.getId(), e.getStatus().name(), e.getCriadaEm(), e.getItensOk(), e.getItensFalha()))
                    .orElse(null);
            return new RoboResumo(r.getId(), r.getNome(), r.getDescricao(), r.isAtivo(), r.getGatilho().name(),
                    r.getAgendaCron(), r.getProximaExecucao(), r.getFluxo().nos().size(), ultima, r.getAtualizadoEm());
        }).toList();
    }

    @GetMapping("/robos/{id}")
    public RoboDetalhe buscar(@PathVariable Long id) {
        return RoboDetalhe.de(servico.buscar(id));
    }

    @PostMapping("/robos")
    @ResponseStatus(HttpStatus.CREATED)
    public RoboDetalhe criar(@RequestBody ServicoRobos.DadosRobo dados) {
        return RoboDetalhe.de(servico.criar(dados));
    }

    @PutMapping("/robos/{id}")
    public RoboDetalhe atualizar(@PathVariable Long id, @RequestBody ServicoRobos.DadosRobo dados) {
        return RoboDetalhe.de(servico.atualizar(id, dados));
    }

    @PostMapping("/robos/{id}/ativar")
    public RoboDetalhe ativar(@PathVariable Long id, @RequestBody Map<String, Boolean> corpo) {
        return RoboDetalhe.de(servico.ativar(id, Boolean.TRUE.equals(corpo.get("ativo"))));
    }

    @PostMapping("/robos/{id}/duplicar")
    @ResponseStatus(HttpStatus.CREATED)
    public RoboDetalhe duplicar(@PathVariable Long id) {
        return RoboDetalhe.de(servico.duplicar(id));
    }

    @DeleteMapping("/robos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void apagar(@PathVariable Long id) {
        servico.apagar(id);
    }

    public record Enfileirada(Long execucaoId) {
    }

    @PostMapping("/robos/{id}/executar")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Enfileirada executar(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> entrada) {
        return new Enfileirada(execucoes.enfileirar(id, OrigemExecucao.MANUAL, entrada).getId());
    }
}
