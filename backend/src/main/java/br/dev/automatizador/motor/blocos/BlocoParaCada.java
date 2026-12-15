package br.dev.automatizador.motor.blocos;

import java.util.List;

import org.springframework.stereotype.Component;

import br.dev.automatizador.motor.Bloco;
import br.dev.automatizador.motor.Contexto;
import br.dev.automatizador.motor.DefinicaoBloco;
import br.dev.automatizador.motor.DefinicaoBloco.Campo;
import br.dev.automatizador.motor.DefinicaoBloco.Opcao;
import br.dev.automatizador.motor.DefinicaoBloco.Saida;
import br.dev.automatizador.motor.Resultado;
import br.dev.automatizador.robo.Fluxo.No;

/** A repetição é feita pelo {@link br.dev.automatizador.motor.Motor}; aqui fica só a definição. */
@Component
public class BlocoParaCada implements Bloco {

    @Override
    public DefinicaoBloco definicao() {
        return new DefinicaoBloco("para_cada", "Repetir para cada", "Lógica",
                "Repete os blocos ligados em \"Cada item\" para cada linha de uma lista. Depois segue por \"Ao terminar\".",
                "repeat",
                List.of(Campo.texto("lista", "Lista", true, "Ex.: {{clientes}}"),
                        Campo.variavel("variavel", "Cada item se chama", "linha"),
                        Campo.selecao("aoFalhar", "Se um item falhar", List.of(
                                new Opcao("continuar", "Anotar a falha e seguir para o próximo"),
                                new Opcao("parar", "Parar o robô")), "continuar", null)),
                List.of(new Saida("cada", "Cada item"), new Saida("fim", "Ao terminar")), 1, false);
    }

    @Override
    public Resultado executar(No no, Contexto ctx) {
        throw new UnsupportedOperationException("Executado pelo motor");
    }
}
