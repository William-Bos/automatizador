package br.dev.automatizador.motor.blocos;

import java.util.List;

import org.springframework.stereotype.Component;

import br.dev.automatizador.motor.Bloco;
import br.dev.automatizador.motor.Contexto;
import br.dev.automatizador.motor.DefinicaoBloco;
import br.dev.automatizador.motor.DefinicaoBloco.Campo;
import br.dev.automatizador.motor.Resultado;
import br.dev.automatizador.robo.Fluxo.No;

/** Só registra o print: o motor já guarda a imagem para blocos de navegador. */
@Component
public class BlocoTirarPrint implements Bloco {

    @Override
    public DefinicaoBloco definicao() {
        return new DefinicaoBloco("tirar_print", "Tirar print", "Navegador",
                "Guarda uma foto da tela no histórico, como comprovante.", "camera",
                List.of(Campo.texto("descricao", "Descrição", false, "Ex.: Comprovante do pedido {{linha.numero}}")),
                DefinicaoBloco.SAIDA_UNICA, 1, true);
    }

    @Override
    public Resultado executar(No no, Contexto ctx) {
        ctx.navegador().pagina();
        var descricao = ctx.texto(no, "descricao");
        return Resultado.ok(descricao.isBlank() ? "Print da tela guardado" : descricao);
    }
}
