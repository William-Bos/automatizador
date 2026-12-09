package br.dev.automatizador.execucao;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.dev.automatizador.arquivo.ArquivoRepository;
import br.dev.automatizador.arquivo.ServicoArquivos;
import br.dev.automatizador.config.NaoEncontrado;

@RestController
@RequestMapping("/api")
public class ExecucaoController {

    private final ServicoExecucoes servico;
    private final PassoRepository passos;
    private final PrintPassoRepository prints;
    private final ServicoArquivos arquivos;

    public ExecucaoController(ServicoExecucoes servico, PassoRepository passos, PrintPassoRepository prints, ServicoArquivos arquivos) {
        this.servico = servico;
        this.passos = passos;
        this.prints = prints;
        this.arquivos = arquivos;
    }

    public record ExecucaoResumo(Long id, Long roboId, String robo, String status, String origem, Instant criadaEm,
                                 Instant iniciadaEm, Instant finalizadaEm, int itensTotal, int itensOk, int itensFalha,
                                 String erro, Long execucaoOrigemId) {
        public static ExecucaoResumo de(Execucao e) {
            return new ExecucaoResumo(e.getId(), e.getRobo().getId(), e.getRobo().getNome(), e.getStatus().name(),
                    e.getOrigem().name(), e.getCriadaEm(), e.getIniciadaEm(), e.getFinalizadaEm(), e.getItensTotal(),
                    e.getItensOk(), e.getItensFalha(), e.getErro(), e.getExecucaoOrigemId());
        }
    }

    public record ExecucaoDetalhe(ExecucaoResumo execucao, Map<String, Object> entrada, List<Passo> passos,
                                  List<ItemExecucao> itens, List<ArquivoRepository.Resumo> arquivos) {
    }

    @GetMapping("/execucoes")
    public List<ExecucaoResumo> listar(@RequestParam(required = false) Long robo,
                                       @RequestParam(required = false) StatusExecucao status,
                                       @RequestParam(defaultValue = "50") int limite) {
        return servico.listar(robo, status, limite).stream().map(ExecucaoResumo::de).toList();
    }

    @GetMapping("/execucoes/{id}")
    public ExecucaoDetalhe detalhe(@PathVariable Long id) {
        var e = servico.buscar(id);
        var entrada = new java.util.LinkedHashMap<>(e.getEntrada());
        entrada.remove(br.dev.automatizador.motor.Motor.CHAVE_REPROCESSAR);
        return new ExecucaoDetalhe(ExecucaoResumo.de(e), entrada, passos.findByExecucaoIdOrderByOrdemAsc(id),
                servico.itens(id), arquivos.daExecucao(id));
    }

    @PostMapping("/execucoes/{id}/cancelar")
    public ExecucaoResumo cancelar(@PathVariable Long id) {
        return ExecucaoResumo.de(servico.cancelar(id));
    }

    public record PedidoReprocesso(Map<Long, Map<String, Object>> correcoes) {
    }

    @PostMapping("/execucoes/{id}/reprocessar")
    public ExecucaoResumo reprocessar(@PathVariable Long id, @RequestBody(required = false) PedidoReprocesso pedido) {
        return ExecucaoResumo.de(servico.reprocessar(id, pedido == null ? null : pedido.correcoes()));
    }

    @GetMapping("/prints/{passoId}")
    public ResponseEntity<byte[]> print(@PathVariable Long passoId) {
        var print = prints.findById(passoId).orElseThrow(() -> new NaoEncontrado("Print não encontrado"));
        return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG)
                .cacheControl(CacheControl.maxAge(java.time.Duration.ofDays(7)).cachePublic())
                .body(print.getImagem());
    }
}
