package br.dev.automatizador.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Fila, agenda e manutenção rodam sozinhas; nos testes ficam desligadas para controlar cada passo. */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "automatizador.tarefas-automaticas", havingValue = "true", matchIfMissing = true)
public class Agendamentos {
}
