package br.dev.automatizador.motor;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Troca marcações como {{linha.nome}} pelos valores das variáveis da execução.
 * Se o texto for só uma marcação, devolve o valor original (lista, número...), sem virar texto.
 */
public final class Modelo {

    private static final Pattern MARCACAO = Pattern.compile("\\{\\{\\s*([^}]+?)\\s*}}");

    private Modelo() {
    }

    public static Object resolver(String texto, Map<String, Object> variaveis) {
        if (texto == null) {
            return null;
        }
        Matcher unica = MARCACAO.matcher(texto.trim());
        if (unica.matches()) {
            return buscar(unica.group(1), variaveis);
        }
        return resolverTexto(texto, variaveis);
    }

    public static String resolverTexto(String texto, Map<String, Object> variaveis) {
        if (texto == null) {
            return "";
        }
        Matcher m = MARCACAO.matcher(texto);
        var sb = new StringBuilder();
        while (m.find()) {
            Object valor = buscar(m.group(1), variaveis);
            m.appendReplacement(sb, Matcher.quoteReplacement(valor == null ? "" : String.valueOf(valor)));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    /** Caminho com pontos: linha.nome, pedidos.0.numero, resposta.dados.total. */
    public static Object buscar(String caminho, Map<String, Object> variaveis) {
        Object atual = variaveis;
        for (String parte : caminho.split("\\.")) {
            if (atual instanceof Map<?, ?> mapa) {
                atual = acharChave(mapa, parte);
            } else if (atual instanceof List<?> lista) {
                if ("total".equals(parte) || "quantidade".equals(parte)) {
                    atual = lista.size();
                    continue;
                }
                try {
                    int i = Integer.parseInt(parte);
                    atual = i >= 0 && i < lista.size() ? lista.get(i) : null;
                } catch (NumberFormatException e) {
                    return null;
                }
            } else {
                return null;
            }
        }
        return atual;
    }

    private static Object acharChave(Map<?, ?> mapa, String chave) {
        if (mapa.containsKey(chave)) {
            return mapa.get(chave);
        }
        // Planilhas costumam ter cabeçalhos com maiúsculas e acentos: aceita "nome" para "Nome"
        String procurada = normalizar(chave);
        for (var e : mapa.entrySet()) {
            if (normalizar(String.valueOf(e.getKey())).equals(procurada)) {
                return e.getValue();
            }
        }
        return null;
    }

    public static String normalizar(String s) {
        return java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase()
                .replaceAll("[^a-z0-9]", "");
    }
}
