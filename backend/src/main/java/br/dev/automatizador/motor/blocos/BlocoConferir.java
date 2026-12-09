package br.dev.automatizador.motor.blocos;

import java.util.List;

import org.springframework.stereotype.Component;


import br.dev.automatizador.motor.Bloco;
import br.dev.automatizador.motor.Contexto;
import br.dev.automatizador.motor.DefinicaoBloco;
import br.dev.automatizador.motor.DefinicaoBloco.Campo;
import br.dev.automatizador.motor.FalhaPasso;
import br.dev.automatizador.motor.Resultado;
import br.dev.automatizador.robo.Fluxo.No;

/**
 * Depois de salvar algo, confere se o sistema mostrou sucesso ou erro. Se mostrou erro, o item falha
 * com a mensagem do próprio sistema (ex.: "CPF inválido"), que aparece na tela de execuções.
 */
@Component
public class BlocoConferir implements Bloco {

    @Override
    public DefinicaoBloco definicao() {
        return new DefinicaoBloco("conferir", "Conferir resultado", "Navegador",
                "Confere se o sistema aceitou. Se aparecer a mensagem de erro, marca a linha como falha com o motivo.",
                "badge-check",
                List.of(Campo.alvo("sucesso", "Mensagem de sucesso", "Seletor ou texto que só aparece quando dá certo. Ex.: .alerta-sucesso"),
                        Campo.texto("erro", "Mensagem de erro", false, "Seletor ou texto que aparece quando dá errado. Ex.: .alerta-erro"),
                        Campo.numero("segundos", "Esperar até (segundos)", 10, null)),
                DefinicaoBloco.SAIDA_UNICA, 1, true);
    }

    @Override
    public Resultado executar(No no, Contexto ctx) {
        var nav = ctx.navegador();
        var textoSucesso = ctx.texto(no, "sucesso");
        var textoErro = ctx.texto(no, "erro");
        int segundos = Math.max(1, no.inteiro("segundos", 10));
        long limite = System.currentTimeMillis() + segundos * 1000L;
        do {
            if (!textoErro.isBlank()) {
                var erro = nav.encontrarAgora(textoErro);
                if (erro != null) {
                    throw new FalhaPasso("O sistema recusou: " + erro.innerText().trim(), false);
                }
            }
            var sucesso = nav.encontrarAgora(textoSucesso);
            if (sucesso != null) {
                var mensagem = sucesso.innerText().trim();
                return Resultado.ok("Sistema confirmou: " + mensagem, mensagem);
            }
            nav.pagina().waitForTimeout(200);
        } while (System.currentTimeMillis() < limite);
        throw new FalhaPasso("O sistema não confirmou o resultado em " + segundos + " s");
    }
}
