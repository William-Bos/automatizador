package br.dev.automatizador.motor;

import java.util.List;

/** Como o bloco aparece no editor: nome, explicação, campos de configuração e saídas. */
public record DefinicaoBloco(
        String tipo,
        String nome,
        String categoria,
        String descricao,
        String icone,
        List<Campo> campos,
        List<Saida> saidas,
        int tentativasPadrao,
        boolean usaNavegador) {

    public record Campo(String nome, String rotulo, String tipo, boolean obrigatorio, String ajuda,
                        List<Opcao> opcoes, Object padrao) {

        public static Campo texto(String nome, String rotulo, boolean obrigatorio, String ajuda) {
            return new Campo(nome, rotulo, "texto", obrigatorio, ajuda, List.of(), null);
        }

        public static Campo alvo(String nome, String rotulo, String ajuda) {
            return new Campo(nome, rotulo, "alvo", true, ajuda, List.of(), null);
        }

        public static Campo variavel(String nome, String rotulo, String padrao) {
            return new Campo(nome, rotulo, "variavel", true,
                    "Nome para usar depois nos outros blocos, ex.: {{" + padrao + "}}", List.of(), padrao);
        }

        public static Campo selecao(String nome, String rotulo, List<Opcao> opcoes, Object padrao, String ajuda) {
            return new Campo(nome, rotulo, "selecao", true, ajuda, opcoes, padrao);
        }

        public static Campo multilinha(String nome, String rotulo, boolean obrigatorio, String ajuda) {
            return new Campo(nome, rotulo, "multilinha", obrigatorio, ajuda, List.of(), null);
        }

        public static Campo numero(String nome, String rotulo, Object padrao, String ajuda) {
            return new Campo(nome, rotulo, "numero", false, ajuda, List.of(), padrao);
        }
    }

    public record Opcao(String valor, String rotulo) {
    }

    public record Saida(String id, String rotulo) {
    }

    public static final List<Saida> SAIDA_UNICA = List.of(new Saida("proximo", ""));
}
