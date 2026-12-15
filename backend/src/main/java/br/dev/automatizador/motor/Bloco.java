package br.dev.automatizador.motor;

import br.dev.automatizador.robo.Fluxo.No;

public interface Bloco {

    DefinicaoBloco definicao();

    Resultado executar(No no, Contexto ctx);

    default String tipo() {
        return definicao().tipo();
    }
}
