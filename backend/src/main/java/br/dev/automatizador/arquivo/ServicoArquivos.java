package br.dev.automatizador.arquivo;

import java.time.Clock;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.dev.automatizador.config.NaoEncontrado;
import br.dev.automatizador.config.RegraNegocio;
import br.dev.automatizador.motor.FalhaPasso;

@Service
public class ServicoArquivos {

    private final ArquivoRepository repositorio;
    private final Clock relogio;

    public ServicoArquivos(ArquivoRepository repositorio, Clock relogio) {
        this.repositorio = repositorio;
        this.relogio = relogio;
    }

    @Transactional(readOnly = true)
    public List<ArquivoRepository.Resumo> listar() {
        return repositorio.listar();
    }

    @Transactional(readOnly = true)
    public List<ArquivoRepository.Resumo> daExecucao(Long execucaoId) {
        return repositorio.daExecucao(execucaoId);
    }

    @Transactional
    public Arquivo salvar(String nome, String tipo, byte[] conteudo, String origem, Long execucaoId) {
        var limpo = nome == null ? "" : nome.replaceAll("[\\\\/:*?\"<>|]", "-").trim();
        if (limpo.isBlank()) {
            throw new RegraNegocio("Dê um nome ao arquivo");
        }
        if (conteudo.length > 5 * 1024 * 1024) {
            throw new RegraNegocio("Arquivo maior que 5 MB");
        }
        return repositorio.save(new Arquivo(limpo, tipo == null ? Planilhas.tipoDe(limpo) : tipo, conteudo, origem, execucaoId, relogio.instant()));
    }

    @Transactional(readOnly = true)
    public Arquivo buscar(Long id) {
        var a = repositorio.findById(id).orElseThrow(() -> new NaoEncontrado("Arquivo não encontrado"));
        a.getConteudo();
        return a;
    }

    @Transactional(readOnly = true)
    public byte[] conteudoPorNome(String nome) {
        return repositorio.findFirstByNomeIgnoreCaseOrderByCriadoEmDescIdDesc(nome.trim())
                .map(Arquivo::getConteudo)
                .orElseThrow(() -> new FalhaPasso("Não achei o arquivo \"" + nome + "\" em Arquivos", false));
    }

    @Transactional
    public void apagar(Long id) {
        repositorio.deleteById(id);
    }
}
