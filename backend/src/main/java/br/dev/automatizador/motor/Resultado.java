package br.dev.automatizador.motor;

/**
 * O que um bloco devolve: por qual saída seguir, uma frase do que foi feito e um resumo do dado produzido.
 */
public record Resultado(String saida, String detalhe, Object dado) {

    public static Resultado ok(String detalhe) {
        return new Resultado("proximo", detalhe, null);
    }

    public static Resultado ok(String detalhe, Object dado) {
        return new Resultado("proximo", detalhe, dado);
    }

    public static Resultado saida(String saida, String detalhe) {
        return new Resultado(saida, detalhe, null);
    }
}
