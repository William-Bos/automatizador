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
public class BlocoDigitar implements Bloco {

    @Override
    public DefinicaoBloco definicao() {
        return new DefinicaoBloco("digitar", "Preencher campo", "Navegador",
                "Escreve um texto num campo do formulário. Pode usar dados da planilha, como {{linha.nome}}.",
                "keyboard",
                List.of(Campo.alvo("alvo", "Campo", "Nome do campo como aparece na tela. Ex.: E-mail"),
                        Campo.texto("texto", "Texto", false, "Ex.: {{linha.email}}"),
                        new Campo("secreto", "Esconder no histórico", "booleano", false,
                                "Use para senhas: o texto não aparece nas execuções", List.of(), false)),
                DefinicaoBloco.SAIDA_UNICA, 2, true);
    }

    @Override
    public Resultado executar(No no, Contexto ctx) {
        var alvo = ctx.texto(no, "alvo");
        var texto = ctx.texto(no, "texto");
        ctx.navegador().localizar(alvo).fill(texto);
        boolean secreto = Boolean.parseBoolean(no.texto("secreto"));
        return Resultado.ok("Preencheu \"" + alvo + "\" com " + (secreto ? "••••••" : "\"" + texto + "\""));
    }
}
