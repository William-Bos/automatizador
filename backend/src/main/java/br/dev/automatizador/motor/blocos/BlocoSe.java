package br.dev.automatizador.motor.blocos;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

import org.springframework.stereotype.Component;

import br.dev.automatizador.motor.Bloco;
import br.dev.automatizador.motor.Contexto;
import br.dev.automatizador.motor.DefinicaoBloco;
import br.dev.automatizador.motor.DefinicaoBloco.Campo;
import br.dev.automatizador.motor.DefinicaoBloco.Opcao;
import br.dev.automatizador.motor.DefinicaoBloco.Saida;
import br.dev.automatizador.motor.Resultado;
import br.dev.automatizador.robo.Fluxo.No;

@Component
public class BlocoSe implements Bloco {

    @Override
    public DefinicaoBloco definicao() {
        return new DefinicaoBloco("se", "Se / senão", "Lógica",
                "Segue um caminho ou outro conforme uma condição.", "split",
                List.of(Campo.texto("valor", "Valor", true, "Ex.: {{status}}"),
                        Campo.selecao("operador", "Condição", List.of(
                                new Opcao("igual", "é igual a"), new Opcao("diferente", "é diferente de"),
                                new Opcao("contem", "contém"), new Opcao("nao_contem", "não contém"),
                                new Opcao("maior", "é maior que"), new Opcao("menor", "é menor que"),
                                new Opcao("vazio", "está vazio"), new Opcao("preenchido", "está preenchido")), "igual", null),
                        Campo.texto("comparar", "Comparar com", false, "Ex.: Enviado")),
                List.of(new Saida("sim", "Sim"), new Saida("nao", "Não")), 1, false);
    }

    @Override
    public Resultado executar(No no, Contexto ctx) {
        var valor = ctx.valor(no, "valor");
        var texto = valor == null ? "" : valor instanceof Collection<?> c ? String.valueOf(c.size()) : String.valueOf(valor).trim();
        var comparar = ctx.texto(no, "comparar").trim();
        var operador = no.texto("operador").isBlank() ? "igual" : no.texto("operador");
        boolean sim = switch (operador) {
            case "igual" -> texto.equalsIgnoreCase(comparar);
            case "diferente" -> !texto.equalsIgnoreCase(comparar);
            case "contem" -> texto.toLowerCase().contains(comparar.toLowerCase());
            case "nao_contem" -> !texto.toLowerCase().contains(comparar.toLowerCase());
            case "maior" -> numero(texto).compareTo(numero(comparar)) > 0;
            case "menor" -> numero(texto).compareTo(numero(comparar)) < 0;
            case "vazio" -> texto.isEmpty() || "0".equals(texto) && valor instanceof Collection<?>;
            case "preenchido" -> !(texto.isEmpty() || "0".equals(texto) && valor instanceof Collection<?>);
            default -> false;
        };
        var frase = "\"" + texto + "\" " + operador.replace('_', ' ') + (comparar.isEmpty() ? "" : " \"" + comparar + "\"");
        return Resultado.saida(sim ? "sim" : "nao", frase + " → " + (sim ? "Sim" : "Não"));
    }

    /** Aceita "R$ 1.234,56", "1234.56" e "12". */
    static BigDecimal numero(String texto) {
        var limpo = texto.replaceAll("[^0-9,.-]", "");
        if (limpo.contains(",")) {
            limpo = limpo.replace(".", "").replace(',', '.');
        }
        try {
            return limpo.isEmpty() ? BigDecimal.ZERO : new BigDecimal(limpo);
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }
}
