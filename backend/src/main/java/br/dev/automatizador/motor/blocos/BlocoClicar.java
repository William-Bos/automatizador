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
public class BlocoClicar implements Bloco {

    @Override
    public DefinicaoBloco definicao() {
        return new DefinicaoBloco("clicar", "Clicar", "Navegador",
                "Clica num botão, link ou caixa de seleção.", "mouse-pointer-click",
                List.of(Campo.alvo("alvo", "Em quê", "Texto do botão ou link, como aparece na tela. Ex.: Entrar")),
                DefinicaoBloco.SAIDA_UNICA, 2, true);
    }

    @Override
    public Resultado executar(No no, Contexto ctx) {
        var alvo = ctx.texto(no, "alvo");
        var pagina = ctx.navegador().pagina();
        ctx.navegador().localizar(alvo).click();
        pagina.waitForLoadState();
        return Resultado.ok("Clicou em \"" + alvo + "\"");
    }
}
