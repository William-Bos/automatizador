package br.dev.automatizador.motor.blocos;

import java.util.List;

import org.springframework.stereotype.Component;

import br.dev.automatizador.motor.Bloco;
import br.dev.automatizador.motor.Contexto;
import br.dev.automatizador.motor.DefinicaoBloco;
import br.dev.automatizador.motor.DefinicaoBloco.Campo;
import br.dev.automatizador.motor.Resultado;
import br.dev.automatizador.robo.Fluxo.No;

@Component
public class BlocoDefinir implements Bloco {

    @Override
    public DefinicaoBloco definicao() {
        return new DefinicaoBloco("definir", "Guardar valor", "Planilhas e dados",
                "Guarda um valor com um nome, para usar nos próximos blocos.", "variable",
                List.of(Campo.variavel("variavel", "Nome", "valor"),
                        Campo.texto("valor", "Valor", false, "Ex.: {{linha.numero}}")),
                DefinicaoBloco.SAIDA_UNICA, 1, false);
    }

    @Override
    public Resultado executar(No no, Contexto ctx) {
        var valor = ctx.valor(no, "valor");
        ctx.definir(no.texto("variavel"), valor);
        return Resultado.ok(no.texto("variavel") + " = " + valor);
    }
}
