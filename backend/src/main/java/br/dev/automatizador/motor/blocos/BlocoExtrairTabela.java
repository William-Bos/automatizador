package br.dev.automatizador.motor.blocos;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import br.dev.automatizador.motor.Bloco;
import br.dev.automatizador.motor.Contexto;
import br.dev.automatizador.motor.DefinicaoBloco;
import br.dev.automatizador.motor.DefinicaoBloco.Campo;
import br.dev.automatizador.motor.Resultado;
import br.dev.automatizador.robo.Fluxo.No;

@Component
public class BlocoExtrairTabela implements Bloco {

    private static final int LIMITE_PAGINAS = 30;

    private static final String LER_TABELA = """
            t => {
              const limpa = s => (s || '').replace(/\\s+/g, ' ').trim();
              const cab = [...t.querySelectorAll('thead th')].map(th => limpa(th.innerText));
              const linhas = [...t.querySelectorAll('tbody tr')].map(tr => [...tr.querySelectorAll('td')].map(td => limpa(td.innerText)));
              return { cab, linhas };
            }
            """;

    @Override
    public DefinicaoBloco definicao() {
        return new DefinicaoBloco("extrair_tabela", "Copiar tabela", "Navegador",
                "Copia as linhas de uma tabela da página. Se tiver várias páginas, o robô vai passando sozinho.",
                "table",
                List.of(Campo.texto("alvo", "Tabela", false, "Seletor CSS da tabela. Vazio = primeira tabela da página"),
                        Campo.texto("proximaPagina", "Botão de próxima página", false, "Ex.: Próxima ›. Vazio = só a página atual"),
                        Campo.variavel("variavel", "Guardar como", "tabela")),
                DefinicaoBloco.SAIDA_UNICA, 2, true);
    }

    @Override
    @SuppressWarnings("unchecked")
    public Resultado executar(No no, Contexto ctx) {
        var nav = ctx.navegador();
        var alvo = ctx.texto(no, "alvo");
        var seletor = alvo.isBlank() ? "table" : alvo;
        var proxima = ctx.texto(no, "proximaPagina");
        var linhas = new ArrayList<Map<String, Object>>();
        int paginas = 0;
        while (true) {
            var tabela = nav.pagina().locator(seletor).first();
            var dados = (Map<String, Object>) tabela.evaluate(LER_TABELA);
            var cab = (List<String>) dados.get("cab");
            for (var celulas : (List<List<String>>) dados.get("linhas")) {
                if (celulas.size() == 1 && cab.size() > 1) {
                    continue; // linha de "nenhum registro"
                }
                var linha = new LinkedHashMap<String, Object>();
                for (int i = 0; i < celulas.size(); i++) {
                    var coluna = i < cab.size() && !cab.get(i).isBlank() ? cab.get(i) : "Coluna " + (i + 1);
                    linha.put(coluna, celulas.get(i));
                }
                linhas.add(linha);
            }
            paginas++;
            if (proxima.isBlank() || paginas >= LIMITE_PAGINAS) {
                break;
            }
            var botao = nav.encontrarAgora(proxima);
            if (botao == null || !botao.isEnabled() || "true".equals(botao.getAttribute("aria-disabled"))) {
                break;
            }
            botao.click();
            nav.pagina().waitForLoadState();
        }
        ctx.definir(no.texto("variavel"), linhas);
        var detalhe = "Copiou " + linhas.size() + (linhas.size() == 1 ? " linha" : " linhas")
                + (paginas > 1 ? " de " + paginas + " páginas" : "");
        return Resultado.ok(detalhe, linhas.size() > 5 ? linhas.subList(0, 5) : linhas);
    }
}
