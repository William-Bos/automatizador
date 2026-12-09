package br.dev.automatizador.motor.blocos;

import java.util.List;

import org.springframework.stereotype.Component;

import com.microsoft.playwright.options.SelectOption;

import br.dev.automatizador.motor.Bloco;
import br.dev.automatizador.motor.Contexto;
import br.dev.automatizador.motor.DefinicaoBloco;
import br.dev.automatizador.motor.DefinicaoBloco.Campo;
import br.dev.automatizador.motor.FalhaPasso;
import br.dev.automatizador.motor.Resultado;
import br.dev.automatizador.robo.Fluxo.No;

@Component
public class BlocoSelecionar implements Bloco {

    @Override
    public DefinicaoBloco definicao() {
        return new DefinicaoBloco("selecionar", "Escolher opção", "Navegador",
                "Escolhe uma opção numa lista (caixa de seleção).", "list",
                List.of(Campo.alvo("alvo", "Lista", "Nome da lista como aparece na tela. Ex.: Estado"),
                        Campo.texto("opcao", "Opção", true, "Texto ou valor da opção. Ex.: {{linha.uf}}")),
                DefinicaoBloco.SAIDA_UNICA, 2, true);
    }

    @Override
    public Resultado executar(No no, Contexto ctx) {
        var alvo = ctx.texto(no, "alvo");
        var opcao = ctx.texto(no, "opcao").trim();
        var lista = ctx.navegador().localizar(alvo);
        try {
            lista.selectOption(new SelectOption().setLabel(opcao), new com.microsoft.playwright.Locator.SelectOptionOptions().setTimeout(2_000));
        } catch (RuntimeException porTexto) {
            try {
                lista.selectOption(opcao, new com.microsoft.playwright.Locator.SelectOptionOptions().setTimeout(2_000));
            } catch (RuntimeException porValor) {
                throw new FalhaPasso("A lista \"" + alvo + "\" não tem a opção \"" + opcao + "\"", false);
            }
        }
        return Resultado.ok("Escolheu \"" + opcao + "\" em \"" + alvo + "\"");
    }
}
