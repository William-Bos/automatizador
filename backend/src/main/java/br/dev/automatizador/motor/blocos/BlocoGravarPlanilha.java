package br.dev.automatizador.motor.blocos;

import java.util.List;

import org.springframework.stereotype.Component;

import br.dev.automatizador.arquivo.Arquivo;
import br.dev.automatizador.arquivo.Planilhas;
import br.dev.automatizador.motor.Bloco;
import br.dev.automatizador.motor.Contexto;
import br.dev.automatizador.motor.DefinicaoBloco;
import br.dev.automatizador.motor.DefinicaoBloco.Campo;
import br.dev.automatizador.motor.FalhaPasso;
import br.dev.automatizador.motor.Resultado;
import br.dev.automatizador.robo.Fluxo.No;

@Component
public class BlocoGravarPlanilha implements Bloco {

    @Override
    public DefinicaoBloco definicao() {
        return new DefinicaoBloco("gravar_planilha", "Gerar planilha", "Planilhas e dados",
                "Gera uma planilha com uma lista (ex.: tabela copiada ou resultados) e guarda em Arquivos.",
                "file-output",
                List.of(Campo.texto("lista", "Lista", true, "Ex.: {{pedidos}}"),
                        Campo.texto("nome", "Nome do arquivo", true, "Termine com .xlsx (Excel) ou .csv. Ex.: pedidos-{{data}}.xlsx")),
                DefinicaoBloco.SAIDA_UNICA, 1, false);
    }

    @Override
    public Resultado executar(No no, Contexto ctx) {
        var valor = ctx.valor(no, "lista");
        if (valor == null) {
            valor = List.of();
        }
        if (!(valor instanceof List<?> lista)) {
            throw new FalhaPasso("\"" + no.texto("lista") + "\" não é uma lista. Use, por exemplo, {{pedidos}}", false);
        }
        var nome = ctx.texto(no, "nome");
        byte[] conteudo = Planilhas.gravar(nome, lista);
        ctx.arquivos().salvar(nome, Planilhas.tipoDe(nome), conteudo, Arquivo.GERADO);
        return Resultado.ok("Gerou " + nome + " com " + lista.size() + " linhas", nome);
    }
}
