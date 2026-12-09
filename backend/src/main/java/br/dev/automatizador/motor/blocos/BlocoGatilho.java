package br.dev.automatizador.motor.blocos;

import java.util.List;

import org.springframework.stereotype.Component;

import br.dev.automatizador.motor.Bloco;
import br.dev.automatizador.motor.Contexto;
import br.dev.automatizador.motor.DefinicaoBloco;
import br.dev.automatizador.motor.DefinicaoBloco.Campo;
import br.dev.automatizador.motor.DefinicaoBloco.Opcao;
import br.dev.automatizador.motor.Resultado;
import br.dev.automatizador.robo.Fluxo.No;

@Component
public class BlocoGatilho implements Bloco {

    @Override
    public DefinicaoBloco definicao() {
        return new DefinicaoBloco("gatilho", "Quando começar", "Início",
                "Define quando o robô trabalha: quando você mandar, num horário fixo ou quando outro sistema avisar.",
                "play",
                List.of(
                        Campo.selecao("tipo", "Começar", List.of(
                                new Opcao("MANUAL", "Quando eu clicar em Executar"),
                                new Opcao("AGENDADO", "Num horário agendado"),
                                new Opcao("WEBHOOK", "Quando outro sistema chamar (webhook)")), "MANUAL", null),
                        Campo.selecao("frequencia", "Repetir", List.of(
                                new Opcao("diario", "Todo dia"),
                                new Opcao("dias_uteis", "De segunda a sexta"),
                                new Opcao("a_cada_horas", "A cada X horas")), "dias_uteis", "Só para agendado"),
                        new Campo("hora", "Horário", "hora", false, "Só para agendado", List.of(), "07:00"),
                        Campo.numero("intervaloHoras", "A cada quantas horas", 2, "Só para \"A cada X horas\"")),
                DefinicaoBloco.SAIDA_UNICA, 1, false);
    }

    @Override
    public Resultado executar(No no, Contexto ctx) {
        return Resultado.ok("Robô iniciado");
    }
}
