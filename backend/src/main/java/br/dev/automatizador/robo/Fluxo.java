package br.dev.automatizador.robo;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Desenho do robô: blocos (nós) e as ligações entre eles, no formato salvo pelo editor. */
public record Fluxo(List<No> nos, List<Ligacao> ligacoes) {

    public Fluxo {
        nos = nos == null ? new ArrayList<>() : nos;
        ligacoes = ligacoes == null ? new ArrayList<>() : ligacoes;
    }

    public record Posicao(double x, double y) {
    }

    public record No(String id, String tipo, String rotulo, Posicao posicao, Map<String, Object> config) {
        public No {
            config = config == null ? Map.of() : config;
        }

        public String texto(String campo) {
            var valor = config.get(campo);
            return valor == null ? "" : String.valueOf(valor);
        }

        public int inteiro(String campo, int padrao) {
            var valor = config.get(campo);
            if (valor instanceof Number n) {
                return n.intValue();
            }
            try {
                return valor == null || String.valueOf(valor).isBlank() ? padrao : Integer.parseInt(String.valueOf(valor).trim());
            } catch (NumberFormatException e) {
                return padrao;
            }
        }
    }

    /** {@code saida} indica de qual saída do bloco a ligação parte: proximo, sim, nao, cada, fim. */
    public record Ligacao(String id, String origem, String destino, String saida) {
        public String saidaOuPadrao() {
            return saida == null || saida.isBlank() ? "proximo" : saida;
        }
    }

    public Optional<No> no(String id) {
        return nos.stream().filter(n -> n.id().equals(id)).findFirst();
    }

    public Optional<No> gatilho() {
        return nos.stream().filter(n -> "gatilho".equals(n.tipo())).findFirst();
    }

    public Optional<No> seguinte(String origem, String saida) {
        return ligacoes.stream()
                .filter(l -> l.origem().equals(origem) && l.saidaOuPadrao().equals(saida))
                .findFirst()
                .flatMap(l -> no(l.destino()));
    }
}
