package br.dev.automatizador.motor.blocos;

import java.io.IOException;
import java.nio.file.Files;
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
public class BlocoBaixarArquivo implements Bloco {

    @Override
    public DefinicaoBloco definicao() {
        return new DefinicaoBloco("baixar_arquivo", "Baixar arquivo", "Navegador",
                "Clica num botão de download e guarda o arquivo em Arquivos.", "download",
                List.of(Campo.alvo("alvo", "Botão de download", "Ex.: Exportar CSV"),
                        Campo.texto("nome", "Salvar com o nome", false, "Vazio = nome original. Ex.: pedidos-{{data}}.csv"),
                        Campo.variavel("variavel", "Guardar nome como", "arquivo")),
                DefinicaoBloco.SAIDA_UNICA, 2, true);
    }

    @Override
    public Resultado executar(No no, Contexto ctx) {
        var nav = ctx.navegador();
        var alvo = ctx.texto(no, "alvo");
        var download = nav.pagina().waitForDownload(() -> nav.localizar(alvo).click());
        var nome = ctx.texto(no, "nome").isBlank() ? download.suggestedFilename() : ctx.texto(no, "nome");
        try {
            byte[] conteudo = Files.readAllBytes(download.path());
            ctx.arquivos().salvar(nome, Planilhas.tipoDe(nome), conteudo, Arquivo.BAIXADO);
            ctx.definir(no.texto("variavel"), nome);
            return Resultado.ok("Baixou " + nome + " (" + Math.max(1, conteudo.length / 1024) + " KB)", nome);
        } catch (IOException e) {
            throw new FalhaPasso("Não consegui salvar o arquivo baixado: " + e.getMessage());
        }
    }
}
