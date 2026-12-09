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
public class BlocoLerTexto implements Bloco {

    @Override
    public DefinicaoBloco definicao() {
        return new DefinicaoBloco("ler_texto", "Ler da tela", "Navegador",
                "Copia um texto da página (ex.: código gerado, status, valor) para usar depois.", "scan-text",
                List.of(Campo.alvo("alvo", "De onde", "Texto vizinho ou seletor CSS. Ex.: #codigo"),
                        Campo.variavel("variavel", "Guardar como", "codigo")),
                DefinicaoBloco.SAIDA_UNICA, 2, true);
    }

    @Override
    public Resultado executar(No no, Contexto ctx) {
        var alvo = ctx.texto(no, "alvo");
        var texto = ctx.navegador().localizar(alvo).innerText().trim();
        ctx.definir(no.texto("variavel"), texto);
        return Resultado.ok("Leu \"" + texto + "\"", texto);
    }
}
