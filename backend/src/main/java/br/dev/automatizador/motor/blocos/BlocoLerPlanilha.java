package br.dev.automatizador.motor.blocos;

import java.util.List;

import org.springframework.stereotype.Component;

import br.dev.automatizador.arquivo.Planilhas;
import br.dev.automatizador.motor.Bloco;
import br.dev.automatizador.motor.Contexto;
import br.dev.automatizador.motor.DefinicaoBloco;
import br.dev.automatizador.motor.DefinicaoBloco.Campo;
import br.dev.automatizador.motor.Resultado;
import br.dev.automatizador.robo.Fluxo.No;

@Component
public class BlocoLerPlanilha implements Bloco {

    @Override
    public DefinicaoBloco definicao() {
        return new DefinicaoBloco("ler_planilha", "Ler planilha", "Planilhas e dados",
                "Lê uma planilha (Excel ou CSV) enviada em Arquivos. Cada linha vira um item.", "file-spreadsheet",
                List.of(new Campo("arquivo", "Planilha", "arquivo", true, "Usa a versão mais recente com esse nome", List.of(), null),
                        Campo.variavel("variavel", "Guardar como", "linhas")),
                DefinicaoBloco.SAIDA_UNICA, 1, false);
    }

    @Override
    public Resultado executar(No no, Contexto ctx) {
        var nome = ctx.texto(no, "arquivo");
        var linhas = Planilhas.ler(nome, ctx.arquivos().ler(nome));
        ctx.definir(no.texto("variavel"), linhas);
        var colunas = linhas.isEmpty() ? "" : " (colunas: " + String.join(", ", linhas.getFirst().keySet()) + ")";
        return Resultado.ok("Leu " + linhas.size() + " linhas de " + nome + colunas,
                linhas.size() > 3 ? linhas.subList(0, 3) : linhas);
    }
}
