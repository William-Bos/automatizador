package br.dev.automatizador.painel;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.dev.automatizador.config.Propriedades;
import br.dev.automatizador.execucao.ExecucaoController.ExecucaoResumo;
import br.dev.automatizador.execucao.ExecucaoRepository;
import br.dev.automatizador.execucao.StatusExecucao;
import br.dev.automatizador.robo.Gatilho;
import br.dev.automatizador.robo.RoboRepository;

/** Números da tela Início: o que os robôs fizeram e quanto tempo de trabalho manual pouparam. */
@RestController
@RequestMapping("/api/inicio")
public class PainelController {

    private final ExecucaoRepository execucoes;
    private final RoboRepository robos;
    private final Clock relogio;
    private final Propriedades propriedades;

    public PainelController(ExecucaoRepository execucoes, RoboRepository robos, Clock relogio, Propriedades propriedades) {
        this.execucoes = execucoes;
        this.robos = robos;
        this.relogio = relogio;
        this.propriedades = propriedades;
    }

    public record Dia(LocalDate data, int sucesso, int parcial, int falha, int itens) {
    }

    public record Agendado(Long roboId, String robo, Instant quando) {
    }

    public record Resumo(int execucoesHoje, int itensHoje, int falhasHoje, int horasEconomizadas30d, int minutosEconomizados30d,
                         int taxaSucesso30d, int itens30d, int execucoes30d, int robosAtivos, int robosTotal, int naFila, int rodando,
                         List<Dia> dias, List<ExecucaoResumo> ultimas, List<Agendado> proximos) {
    }

    @GetMapping
    @Transactional(readOnly = true)
    public Resumo resumo() {
        var fuso = propriedades.fuso();
        var hoje = LocalDate.now(relogio.withZone(fuso));
        var inicio30 = hoje.minusDays(29).atStartOfDay(fuso).toInstant();
        var lista = execucoes.findByCriadaEmGreaterThanEqual(inicio30);

        int execHoje = 0, itensHoje = 0, falhasHoje = 0, minutos = 0, terminadas = 0, sucesso = 0, naFila = 0, rodando = 0;
        var dias = new ArrayList<int[]>();
        for (int i = 0; i < 14; i++) {
            dias.add(new int[4]);
        }
        for (var e : lista) {
            var dia = LocalDate.ofInstant(e.getCriadaEm(), fuso);
            if (e.getStatus() == StatusExecucao.NA_FILA) {
                naFila++;
            }
            if (e.getStatus() == StatusExecucao.RODANDO) {
                rodando++;
            }
            if (dia.equals(hoje)) {
                execHoje++;
                itensHoje += e.getItensOk();
                if (e.getStatus() == StatusExecucao.FALHA) {
                    falhasHoje++;
                }
            }
            if (e.getStatus().terminada() && e.getStatus() != StatusExecucao.CANCELADA) {
                // taxa de acerto por item de trabalho; execução sem itens conta como um item
                boolean semItens = e.getItensTotal() == 0;
                terminadas += semItens ? 1 : e.getItensOk() + e.getItensFalha();
                sucesso += semItens ? (e.getStatus() == StatusExecucao.SUCESSO ? 1 : 0) : e.getItensOk();
                // uma execução sem itens (ex.: baixar relatório) conta como um item de trabalho manual
                int itens = e.getItensTotal() == 0 && e.getStatus() == StatusExecucao.SUCESSO ? 1 : e.getItensOk();
                minutos += itens * e.getRobo().getMinutosPorItem();
            }
            long atras = Duration.between(dia.atStartOfDay(), hoje.atStartOfDay()).toDays();
            if (atras >= 0 && atras < 14) {
                var d = dias.get(13 - (int) atras);
                switch (e.getStatus()) {
                    case SUCESSO -> d[0]++;
                    case PARCIAL -> d[1]++;
                    case FALHA -> d[2]++;
                    default -> { }
                }
                d[3] += e.getItensOk();
            }
        }
        var serie = new ArrayList<Dia>();
        for (int i = 0; i < 14; i++) {
            var d = dias.get(i);
            serie.add(new Dia(hoje.minusDays(13 - i), d[0], d[1], d[2], d[3]));
        }
        var ultimas = execucoes.listar(null, null, PageRequest.of(0, 6)).stream().map(ExecucaoResumo::de).toList();
        var proximos = robos.findByAtivoTrueAndGatilhoOrderByProximaExecucaoAsc(Gatilho.AGENDADO).stream()
                .filter(r -> r.getProximaExecucao() != null)
                .limit(5)
                .map(r -> new Agendado(r.getId(), r.getNome(), r.getProximaExecucao()))
                .toList();
        var todos = robos.findAll();
        int ativos = (int) todos.stream().filter(r -> r.isAtivo()).count();
        return new Resumo(execHoje, itensHoje, falhasHoje, Math.round(minutos / 60f), minutos,
                terminadas == 0 ? 100 : Math.round(sucesso * 100f / terminadas), terminadas, lista.size(), ativos, todos.size(),
                naFila, rodando, serie, ultimas, proximos);
    }
}
