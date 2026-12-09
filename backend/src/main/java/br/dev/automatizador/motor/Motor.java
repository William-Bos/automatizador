package br.dev.automatizador.motor;

import java.time.Clock;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.microsoft.playwright.PlaywrightException;
import com.microsoft.playwright.TimeoutError;

import br.dev.automatizador.arquivo.ServicoArquivos;
import br.dev.automatizador.config.Propriedades;
import br.dev.automatizador.execucao.Registro;
import br.dev.automatizador.execucao.StatusExecucao;
import br.dev.automatizador.robo.Fluxo;
import br.dev.automatizador.robo.Fluxo.No;

/**
 * Interpreta o desenho do robô: começa no bloco "Quando começar", executa cada bloco, segue pela ligação
 * da saída escolhida e repete os blocos de "Repetir para cada" item a item, anotando falhas por item.
 */
@Service
public class Motor {

    public static final String CHAVE_REPROCESSAR = "_reprocessar";
    private static final int LIMITE_PASSOS = 20_000;
    private static final Logger log = LoggerFactory.getLogger(Motor.class);

    private final Map<String, Bloco> blocos;
    private final Registro registro;
    private final ServicoArquivos arquivos;
    private final Propriedades propriedades;
    private final Clock relogio;

    public Motor(List<Bloco> blocos, Registro registro, ServicoArquivos arquivos, Propriedades propriedades, Clock relogio) {
        this.blocos = blocos.stream().collect(Collectors.toMap(Bloco::tipo, Function.identity()));
        this.registro = registro;
        this.arquivos = arquivos;
        this.propriedades = propriedades;
        this.relogio = relogio;
    }

    public List<DefinicaoBloco> catalogo() {
        var ordem = List.of("gatilho", "abrir_pagina", "clicar", "digitar", "selecionar", "esperar", "conferir",
                "ler_texto", "extrair_tabela", "baixar_arquivo", "tirar_print", "ler_planilha", "gravar_planilha",
                "guardar_linha", "definir", "http", "se", "para_cada");
        return ordem.stream().filter(blocos::containsKey).map(t -> blocos.get(t).definicao()).toList();
    }

    public boolean conhece(String tipo) {
        return blocos.containsKey(tipo);
    }

    /** Estado que muda durante a execução. */
    private static final class Estado {
        final long execucaoId;
        final Fluxo fluxo;
        final Contexto ctx;
        int ordem;
        int total;
        int ok;
        int falha;
        final Map<String, Integer> primeiroItem = new HashMap<>();

        Estado(long execucaoId, Fluxo fluxo, Contexto ctx) {
            this.execucaoId = execucaoId;
            this.fluxo = fluxo;
            this.ctx = ctx;
        }
    }

    @SuppressWarnings("unchecked")
    public void executar(long execucaoId) {
        var carga = registro.carregar(execucaoId);
        var entrada = new LinkedHashMap<>(carga.entrada());
        var reprocessar = (Map<String, List<Map<String, Object>>>) entrada.remove(CHAVE_REPROCESSAR);
        Estado estado = null;
        try (var navegador = new Navegador(propriedades.navegadorVisivel())) {
            Contexto.Arquivos acessoArquivos = new Contexto.Arquivos() {
                @Override
                public byte[] ler(String nome) {
                    return arquivos.conteudoPorNome(nome);
                }

                @Override
                public void salvar(String nome, String tipo, byte[] conteudo, String origem) {
                    arquivos.salvar(nome, tipo, conteudo, origem, execucaoId);
                }
            };
            var ctx = new Contexto(execucaoId, entrada, navegador, acessoArquivos, propriedades.enderecoInterno(),
                    relogio, propriedades.fuso(), reprocessar);
            estado = new Estado(execucaoId, carga.fluxo(), ctx);
            var inicio = carga.fluxo().gatilho().orElseThrow(() -> new FalhaPasso("O robô não tem o bloco \"Quando começar\"", false));
            seguir(inicio, estado, null);
            var status = estado.falha == 0 ? StatusExecucao.SUCESSO : estado.ok == 0 ? StatusExecucao.FALHA : StatusExecucao.PARCIAL;
            var erro = estado.falha == 0 ? null : estado.falha + (estado.falha == 1 ? " item falhou" : " itens falharam");
            registro.finalizar(execucaoId, status, erro);
        } catch (ExecucaoCancelada e) {
            registro.finalizar(execucaoId, StatusExecucao.CANCELADA, e.getMessage());
        } catch (FalhaPasso e) {
            registro.finalizar(execucaoId, StatusExecucao.FALHA, e.getMessage());
        } catch (RuntimeException e) {
            log.error("Erro inesperado na execução {}", execucaoId, e);
            registro.finalizar(execucaoId, StatusExecucao.FALHA, "Erro inesperado: " + e.getMessage());
        } finally {
            if (estado != null) {
                registro.contadores(execucaoId, estado.total, estado.ok, estado.falha);
            }
        }
    }

    private void seguir(No no, Estado est, Integer item) {
        No atual = no;
        while (atual != null) {
            if (++est.ordem > LIMITE_PASSOS) {
                throw new FalhaPasso("O robô passou de " + LIMITE_PASSOS + " passos. Confira se não há um caminho em círculo.", false);
            }
            if (est.ordem % 5 == 0 && registro.cancelada(est.execucaoId)) {
                throw new ExecucaoCancelada();
            }
            if ("para_cada".equals(atual.tipo())) {
                repetir(atual, est, item);
                atual = est.fluxo.seguinte(atual.id(), "fim").orElse(null);
                continue;
            }
            var saida = executarBloco(atual, est, item);
            atual = est.fluxo.seguinte(atual.id(), saida).orElse(null);
        }
    }

    private String executarBloco(No no, Estado est, Integer item) {
        var bloco = blocos.get(no.tipo());
        if (bloco == null) {
            throw new FalhaPasso("Bloco desconhecido: " + no.tipo(), false);
        }
        var def = bloco.definicao();
        var rotulo = no.rotulo() == null || no.rotulo().isBlank() ? def.nome() : no.rotulo();
        var passo = registro.iniciarPasso(est.execucaoId, est.ordem, no.id(), no.tipo(), rotulo, item);
        int maxTentativas = Math.max(1, Math.min(5, no.inteiro("tentativas", def.tentativasPadrao())));
        int tentativa = 0;
        FalhaPasso ultimaFalha = null;
        while (tentativa < maxTentativas) {
            tentativa++;
            try {
                var resultado = bloco.executar(no, est.ctx);
                byte[] print = deveTirarPrint(def, no, est, item, false) ? est.ctx.navegador().print() : null;
                registro.concluirPasso(passo, true, tentativa, resultado.detalhe(), resultado.dado(), print);
                return resultado.saida();
            } catch (FalhaPasso f) {
                ultimaFalha = f;
            } catch (TimeoutError e) {
                ultimaFalha = new FalhaPasso(mensagemTempo(no, est.ctx));
            } catch (PlaywrightException e) {
                ultimaFalha = new FalhaPasso("O navegador não conseguiu: " + primeiraLinha(e.getMessage()));
            } catch (IllegalArgumentException e) {
                ultimaFalha = new FalhaPasso(e.getMessage(), false);
            }
            if (!ultimaFalha.tentarDeNovo()) {
                break;
            }
            if (tentativa < maxTentativas) {
                dormir(800L * (1L << (tentativa - 1)));
            }
        }
        byte[] print = def.usaNavegador() ? est.ctx.navegador().print() : null;
        var detalhe = ultimaFalha.getMessage() + (tentativa > 1 ? " (tentou " + tentativa + " vezes)" : "");
        registro.concluirPasso(passo, false, tentativa, detalhe, null, print);
        throw ultimaFalha;
    }

    /** Guarda print do caminho fora de repetições, do primeiro item de cada repetição e de toda falha. */
    private boolean deveTirarPrint(DefinicaoBloco def, No no, Estado est, Integer item, boolean falhou) {
        if (!def.usaNavegador() || !est.ctx.navegador().aberto()) {
            return false;
        }
        if (falhou || "tirar_print".equals(no.tipo()) || item == null) {
            return true;
        }
        return est.primeiroItem.containsValue(item);
    }

    private void repetir(No no, Estado est, Integer itemPai) {
        var variavel = no.texto("variavel").isBlank() ? "linha" : no.texto("variavel").trim();
        boolean parar = "parar".equals(no.texto("aoFalhar"));
        List<Map.Entry<Integer, Object>> itens = new ArrayList<>();
        var reprocessar = est.ctx.reprocessar().get(no.id());
        if (reprocessar != null) {
            for (var r : reprocessar) {
                itens.add(new AbstractMap.SimpleEntry<>(((Number) r.get("indice")).intValue(), r.get("dados")));
            }
        } else {
            var valor = est.ctx.valor(no, "lista");
            if (!(valor instanceof List<?> lista)) {
                var passo = registro.iniciarPasso(est.execucaoId, est.ordem, no.id(), no.tipo(), rotulo(no), itemPai);
                var msg = "\"" + no.texto("lista") + "\" não é uma lista";
                registro.concluirPasso(passo, false, 1, msg, null, null);
                throw new FalhaPasso(msg, false);
            }
            for (int i = 0; i < lista.size(); i++) {
                itens.add(new AbstractMap.SimpleEntry<>(i, lista.get(i)));
            }
        }
        var passo = registro.iniciarPasso(est.execucaoId, est.ordem, no.id(), no.tipo(), rotulo(no), itemPai);
        registro.criarItens(est.execucaoId, no.id(), itens);
        registro.concluirPasso(passo, true, 1, "Vai repetir para " + itens.size() + (itens.size() == 1 ? " item" : " itens")
                + (reprocessar != null ? " (só os que falharam antes)" : ""), null, null);
        est.total += itens.size();
        registro.contadores(est.execucaoId, est.total, est.ok, est.falha);
        if (!itens.isEmpty()) {
            est.primeiroItem.put(no.id(), itens.getFirst().getKey());
        }
        var corpo = est.fluxo.seguinte(no.id(), "cada").orElse(null);
        for (var item : itens) {
            est.ctx.definir(variavel, item.getValue());
            est.ctx.definir("numeroItem", item.getKey() + 1);
            try {
                if (corpo != null) {
                    seguir(corpo, est, item.getKey());
                }
                est.ok++;
                registro.concluirItem(est.execucaoId, no.id(), item.getKey(), true, null, null);
            } catch (FalhaPasso f) {
                est.falha++;
                registro.concluirItem(est.execucaoId, no.id(), item.getKey(), false, f.getMessage(), null);
                if (parar) {
                    registro.contadores(est.execucaoId, est.total, est.ok, est.falha);
                    throw new FalhaPasso("Parou no item " + (item.getKey() + 1) + ": " + f.getMessage(), false);
                }
            }
            registro.contadores(est.execucaoId, est.total, est.ok, est.falha);
        }
    }

    private static String rotulo(No no) {
        return no.rotulo() == null || no.rotulo().isBlank() ? "Repetir para cada" : no.rotulo();
    }

    private static String mensagemTempo(No no, Contexto ctx) {
        var alvo = ctx.texto(no, "alvo");
        var segundos = (int) (Navegador.TEMPO_LIMITE_MS / 1000);
        return alvo.isBlank()
                ? "A página demorou mais de " + segundos + " s para responder"
                : "Não encontrei \"" + alvo + "\" na tela em " + segundos + " s";
    }

    private static String primeiraLinha(String texto) {
        if (texto == null) {
            return "erro desconhecido";
        }
        var linha = texto.lines().findFirst().orElse(texto);
        return linha.length() > 200 ? linha.substring(0, 200) + "…" : linha;
    }

    private static void dormir(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
