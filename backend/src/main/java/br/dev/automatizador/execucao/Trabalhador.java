package br.dev.automatizador.execucao;

import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import br.dev.automatizador.config.Propriedades;
import br.dev.automatizador.motor.Motor;
import jakarta.annotation.PreDestroy;

/** Pega execuções da fila no Postgres e roda cada uma num navegador próprio. */
@Component
public class Trabalhador {

    private static final Logger log = LoggerFactory.getLogger(Trabalhador.class);

    private final ExecucaoRepository execucoes;
    private final Motor motor;
    private final TransactionTemplate transacao;
    private final Clock relogio;
    private final Semaphore vagas;
    private final ExecutorService executor;
    private final Propriedades propriedades;

    public Trabalhador(ExecucaoRepository execucoes, Motor motor, TransactionTemplate transacao, Clock relogio,
                       Propriedades propriedades) {
        this.execucoes = execucoes;
        this.motor = motor;
        this.transacao = transacao;
        this.relogio = relogio;
        this.propriedades = propriedades;
        int n = Math.max(1, propriedades.trabalhadores());
        this.vagas = new Semaphore(n);
        this.executor = Executors.newFixedThreadPool(n, r -> {
            var t = new Thread(r, "robo");
            t.setDaemon(true);
            return t;
        });
    }

    /** Se o servidor caiu no meio de uma execução, ela não fica "rodando" para sempre. */
    @EventListener(ApplicationReadyEvent.class)
    public void recuperarInterrompidas() {
        transacao.executeWithoutResult(s -> execucoes.findByStatus(StatusExecucao.RODANDO).forEach(e -> {
            e.setStatus(StatusExecucao.FALHA);
            e.setErro("Interrompida: o servidor reiniciou durante a execução. Use Reprocessar.");
            e.setFinalizadaEm(relogio.instant());
        }));
    }

    @Scheduled(fixedDelayString = "${automatizador.fila-intervalo-ms}", initialDelay = 3000)
    public void verificarFila() {
        while (vagas.tryAcquire()) {
            Optional<Long> proxima = transacao.execute(s -> {
                var id = execucoes.proximaDaFila();
                id.ifPresent(i -> execucoes.marcarRodando(i, relogio.instant()));
                return id;
            });
            if (proxima == null || proxima.isEmpty()) {
                vagas.release();
                return;
            }
            long id = proxima.get();
            executor.submit(() -> {
                var inicio = relogio.instant();
                try {
                    motor.executar(id);
                } catch (RuntimeException e) {
                    log.error("Falha ao executar {}", id, e);
                } finally {
                    vagas.release();
                    log.info("Execução {} terminou em {} s", id, Duration.between(inicio, relogio.instant()).toSeconds());
                }
            });
        }
    }

    /** Roda tudo que está na fila e espera terminar (usado nos testes). */
    public void processarTudo() {
        while (true) {
            Optional<Long> proxima = transacao.execute(s -> {
                var id = execucoes.proximaDaFila();
                id.ifPresent(i -> execucoes.marcarRodando(i, relogio.instant()));
                return id;
            });
            if (proxima == null || proxima.isEmpty()) {
                return;
            }
            motor.executar(proxima.get());
        }
    }

    public int trabalhadores() {
        return propriedades.trabalhadores();
    }

    @PreDestroy
    void parar() {
        executor.shutdownNow();
    }
}
