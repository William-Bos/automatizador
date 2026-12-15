package br.dev.automatizador.execucao;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;

import br.dev.automatizador.BaseIntegracao;
import br.dev.automatizador.arquivo.Planilhas;
import br.dev.automatizador.arquivo.ServicoArquivos;

/** Roda os modelos prontos com Chromium de verdade contra o portal do fornecedor e o sistema de gestão. */
class RobosIntegracaoTest extends BaseIntegracao {

    @Autowired
    ServicoExecucoes execucoes;
    @Autowired
    ExecucaoRepository repositorio;
    @Autowired
    ItemExecucaoRepository itens;
    @Autowired
    PassoRepository passos;
    @Autowired
    ServicoArquivos arquivos;

    private Execucao rodar(Long roboId, OrigemExecucao origem, Map<String, Object> entrada) {
        var e = execucoes.enfileirar(roboId, origem, entrada);
        trabalhador.processarTudo();
        return repositorio.findById(e.getId()).orElseThrow();
    }

    @Test
    void cadastraClientesDaPlanilhaEAnotaOsRecusados() {
        var exec = rodar(roboPorNome("Cadastrar clientes da planilha"), OrigemExecucao.MANUAL, Map.of());

        assertThat(exec.getStatus()).isEqualTo(StatusExecucao.PARCIAL);
        assertThat(exec.getItensTotal()).isEqualTo(18);
        assertThat(exec.getItensOk()).isEqualTo(15);
        var falhas = itens.findByExecucaoIdAndStatusOrderByIndiceAsc(exec.getId(), ItemExecucao.FALHA);
        assertThat(falhas).extracting(ItemExecucao::getErro).containsExactly(
                "O sistema recusou: CPF/CNPJ inválido: 123.456.789-00.",
                "O sistema recusou: E-mail inválido: contato.vidaplena.com.br.",
                "O sistema recusou: CPF/CNPJ já cadastrado (cliente C-000102).");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM gestao_cliente", Integer.class)).isEqualTo(3 + 15);

        // a planilha de resultado tem os 15 cadastrados com o código gerado pelo sistema
        var gerados = arquivos.daExecucao(exec.getId());
        assertThat(gerados).hasSize(1);
        var linhas = Planilhas.ler(gerados.getFirst().getNome(), arquivos.buscar(gerados.getFirst().getId()).getConteudo());
        assertThat(linhas).hasSize(15);
        assertThat(linhas.getFirst().get("Código")).asString().startsWith("C-000");

        // senha não aparece no histórico
        assertThat(passos.findByExecucaoIdOrderByOrdemAsc(exec.getId()))
                .noneMatch(p -> p.getDetalhe() != null && p.getDetalhe().contains("prisma@2026"));
    }

    @Test
    void reprocessaSoOsQueFalharamComDadoCorrigido() {
        var exec = rodar(roboPorNome("Cadastrar clientes da planilha"), OrigemExecucao.MANUAL, Map.of());
        var falhas = itens.findByExecucaoIdAndStatusOrderByIndiceAsc(exec.getId(), ItemExecucao.FALHA);
        @SuppressWarnings("unchecked")
        var corrigido = new java.util.LinkedHashMap<>((Map<String, Object>) falhas.getFirst().getDados());
        corrigido.put("CPF/CNPJ", "390.533.447-05");

        var nova = execucoes.reprocessar(exec.getId(), Map.of(falhas.getFirst().getId(), corrigido));
        trabalhador.processarTudo();
        nova = repositorio.findById(nova.getId()).orElseThrow();

        assertThat(nova.getExecucaoOrigemId()).isEqualTo(exec.getId());
        assertThat(nova.getItensTotal()).isEqualTo(3);
        assertThat(nova.getItensOk()).isEqualTo(1);
        assertThat(nova.getStatus()).isEqualTo(StatusExecucao.PARCIAL);
        assertThat(itens.findByExecucaoIdOrderByIndiceAsc(nova.getId())).extracting(ItemExecucao::getIndice)
                .containsExactly(4, 9, 13);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM gestao_cliente WHERE documento = '390.533.447-05'", Integer.class)).isOne();
    }

    @Test
    void tentaDeNovoQuandoOSistemaEstaForaDoAr() {
        gestao.definirInstabilidade(1.0);
        var exec = rodar(roboPorNome("Cadastrar cliente que veio do site"), OrigemExecucao.WEBHOOK,
                Map.of("nome", "Teste", "documento", "52998224725", "email", "t@t.com", "telefone", "1", "cidade", "X", "uf", "SP"));

        assertThat(exec.getStatus()).isEqualTo(StatusExecucao.FALHA);
        var form = passos.findByExecucaoIdOrderByOrdemAsc(exec.getId()).stream()
                .filter(p -> "form".equals(p.getNoId())).findFirst().orElseThrow();
        assertThat(form.getTentativas()).isEqualTo(3);
        assertThat(form.getDetalhe()).contains("503").contains("tentou 3 vezes");
        assertThat(form.isTemPrint()).isTrue();
    }

    @Test
    void baixaPedidosNovosEConfirmaRecebimento() {
        var robo = roboPorNome("Baixar pedidos novos");
        var exec = rodar(robo, OrigemExecucao.AGENDADA, Map.of());

        assertThat(exec.getStatus()).isEqualTo(StatusExecucao.SUCESSO);
        assertThat(exec.getItensOk()).isEqualTo(7);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM portal_pedido WHERE status = 'Novo'", Integer.class)).isZero();
        var planilha = arquivos.daExecucao(exec.getId());
        assertThat(planilha).extracting(a -> a.getNome()).singleElement().asString().startsWith("pedidos-novos-");

        // no dia seguinte sem pedidos novos, segue pelo caminho "Não"
        var segunda = rodar(robo, OrigemExecucao.AGENDADA, Map.of());
        assertThat(segunda.getStatus()).isEqualTo(StatusExecucao.SUCESSO);
        assertThat(segunda.getItensTotal()).isZero();
        assertThat(passos.findByExecucaoIdOrderByOrdemAsc(segunda.getId())).anyMatch(p -> "nada".equals(p.getNoId()));
    }

    @Test
    void consultaPedidosEDestacaCancelados() {
        var exec = rodar(roboPorNome("Consultar situação"), OrigemExecucao.MANUAL, Map.of());

        assertThat(exec.getItensOk()).isEqualTo(9);
        assertThat(itens.findByExecucaoIdAndStatusOrderByIndiceAsc(exec.getId(), ItemExecucao.FALHA))
                .extracting(ItemExecucao::getErro).containsExactly("O sistema recusou: Pedido HZ-10199 não encontrado.");
        var arquivo = arquivos.daExecucao(exec.getId()).getFirst();
        List<Map<String, Object>> linhas = Planilhas.ler(arquivo.getNome(), arquivos.buscar(arquivo.getId()).getConteudo());
        assertThat(linhas).filteredOn(l -> "Cancelado".equals(l.get("Status"))).hasSize(2)
                .allMatch(l -> String.valueOf(l.get("Atenção")).contains("refazer compra"));
    }

    @Test
    void webhookColocaNaFilaComOsDadosRecebidos() {
        var token = jdbc.queryForObject("SELECT webhook_token FROM robo WHERE nome ILIKE '%veio do site%'", String.class);
        var resposta = http.postForEntity("/webhook/" + token, Map.of("nome", "Loja Nova Era Ltda",
                "documento", "11.444.777/0001-61", "email", "compras@novaera.com.br", "telefone", "(11) 4000-1000",
                "cidade", "Osasco", "uf", "SP"), Map.class);
        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);

        trabalhador.processarTudo();
        assertThat(jdbc.queryForObject("SELECT cidade FROM gestao_cliente WHERE documento = '11.444.777/0001-61'", String.class))
                .isEqualTo("Osasco");
        assertThat(http.postForEntity("/webhook/naoexiste", Map.of(), Map.class).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
}
