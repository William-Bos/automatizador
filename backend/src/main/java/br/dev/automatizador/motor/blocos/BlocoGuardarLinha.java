package br.dev.automatizador.motor.blocos;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

import org.springframework.stereotype.Component;

import br.dev.automatizador.motor.Bloco;
import br.dev.automatizador.motor.Contexto;
import br.dev.automatizador.motor.DefinicaoBloco;
import br.dev.automatizador.motor.DefinicaoBloco.Campo;
import br.dev.automatizador.motor.Resultado;
import br.dev.automatizador.robo.Fluxo.No;

/** Monta uma linha (coluna = valor) e adiciona numa lista, para virar planilha no fim. */
@Component
public class BlocoGuardarLinha implements Bloco {

    @Override
    public DefinicaoBloco definicao() {
        return new DefinicaoBloco("guardar_linha", "Anotar resultado", "Planilhas e dados",
                "Anota uma linha numa lista (como um caderno), para gerar uma planilha de resultado no fim.",
                "notebook-pen",
                List.of(Campo.variavel("lista", "Lista", "resultado"),
                        Campo.multilinha("colunas", "Colunas", true, "Uma por linha, no formato Coluna = valor. Ex.: Código = {{codigo}}")),
                DefinicaoBloco.SAIDA_UNICA, 1, false);
    }

    @Override
    @SuppressWarnings("unchecked")
    public Resultado executar(No no, Contexto ctx) {
        var linha = new LinkedHashMap<String, Object>();
        for (var definicao : no.texto("colunas").split("\\R")) {
            int igual = definicao.indexOf('=');
            if (igual <= 0) {
                continue;
            }
            var coluna = definicao.substring(0, igual).trim();
            var valor = br.dev.automatizador.motor.Modelo.resolverTexto(definicao.substring(igual + 1).trim(), ctx.variaveis());
            linha.put(coluna, valor);
        }
        var nomeLista = no.texto("lista").trim();
        var atual = ctx.variaveis().get(nomeLista);
        List<Object> lista = atual instanceof List<?> l ? (List<Object>) l : new ArrayList<>();
        lista.add(linha);
        ctx.definir(nomeLista, lista);
        return Resultado.ok("Anotou em " + nomeLista + " (" + lista.size() + ")", linha);
    }
}
