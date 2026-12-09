package br.dev.automatizador.execucao;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import br.dev.automatizador.config.Propriedades;
import br.dev.automatizador.robo.Gatilho;
import br.dev.automatizador.robo.RoboRepository;
import br.dev.automatizador.robo.ServicoRobos;

/** Coloca na fila os robôs agendados cuja hora chegou e limpa o histórico antigo. */
@Component
public class Agendador {

    private final RoboRepository robos;
    private final ExecucaoRepository execucoes;
    private final ServicoExecucoes servicoExecucoes;
    private final ServicoRobos servicoRobos;
    private final Clock relogio;
    private final Propriedades propriedades;

    public Agendador(RoboRepository robos, ExecucaoRepository execucoes, ServicoExecucoes servicoExecucoes,
                     ServicoRobos servicoRobos, Clock relogio, Propriedades propriedades) {
        this.robos = robos;
        this.execucoes = execucoes;
        this.servicoExecucoes = servicoExecucoes;
        this.servicoRobos = servicoRobos;
        this.relogio = relogio;
        this.propriedades = propriedades;
    }

    @Scheduled(fixedDelay = 30_000, initialDelay = 5_000)
    @Transactional
    public void verificar() {
        var agora = relogio.instant();
        for (var robo : robos.findByAtivoTrueAndGatilhoAndProximaExecucaoLessThanEqual(Gatilho.AGENDADO, agora)) {
            boolean jaNaFila = execucoes.existsByRoboIdAndStatusIn(robo.getId(), List.of(StatusExecucao.NA_FILA, StatusExecucao.RODANDO));
            if (!jaNaFila) {
                servicoExecucoes.enfileirar(robo, OrigemExecucao.AGENDADA, Map.of());
            }
            servicoRobos.recalcularAgenda(robo);
        }
    }

    @Scheduled(cron = "0 15 3 * * *", zone = "America/Sao_Paulo")
    @Transactional
    public void limparHistorico() {
        execucoes.apagarAntigas(relogio.instant().minus(Duration.ofDays(propriedades.manterExecucoesDias())));
    }
}
