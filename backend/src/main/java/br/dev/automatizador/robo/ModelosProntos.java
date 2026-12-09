package br.dev.automatizador.robo;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import br.dev.automatizador.sistemas.GestaoController;
import br.dev.automatizador.sistemas.PortalHorizonteController;

/** Robôs prontos para tarefas comuns de escritório, para começar sem desenhar do zero. */
public final class ModelosProntos {

    private ModelosProntos() {
    }

    public record Modelo(String id, String nome, String descricao, String categoria, int minutosPorItem, Fluxo fluxo) {
    }

    public static List<Modelo> todos() {
        return List.of(cadastrarClientes(), baixarPedidos(), consultarPedidos(), clienteDoSite());
    }

    /** Monta o desenho com posições de uma coluna, deslocando para a direita o que fica dentro de repetições. */
    static final class Desenho {
        private final List<Fluxo.No> nos = new ArrayList<>();
        private final List<Fluxo.Ligacao> ligacoes = new ArrayList<>();

        Desenho no(String id, String tipo, String rotulo, double x, double y, Object... config) {
            var mapa = new LinkedHashMap<String, Object>();
            for (int i = 0; i < config.length; i += 2) {
                mapa.put((String) config[i], config[i + 1]);
            }
            nos.add(new Fluxo.No(id, tipo, rotulo, new Fluxo.Posicao(x, y), mapa));
            return this;
        }

        Desenho liga(String origem, String destino) {
            return liga(origem, destino, "proximo");
        }

        Desenho liga(String origem, String destino, String saida) {
            ligacoes.add(new Fluxo.Ligacao(origem + "-" + saida + "-" + destino, origem, destino, saida));
            return this;
        }

        /** Liga em sequência: a → b → c. */
        Desenho cadeia(String... ids) {
            for (int i = 0; i + 1 < ids.length; i++) {
                liga(ids[i], ids[i + 1]);
            }
            return this;
        }

        Fluxo fluxo() {
            return new Fluxo(nos, ligacoes);
        }
    }

    private static final double PASSO = 118;
    private static final double CORPO = 380;

    static Modelo cadastrarClientes() {
        var d = new Desenho()
                .no("inicio", "gatilho", "Quando eu mandar", 0, 0, "tipo", "MANUAL")
                .no("planilha", "ler_planilha", "Ler clientes novos", 0, PASSO, "arquivo", "clientes-novos.xlsx", "variavel", "clientes")
                .no("login", "abrir_pagina", "Abrir o SIG Prisma", 0, PASSO * 2, "url", "/sistemas/gestao/login")
                .no("usuario", "digitar", "Usuário", 0, PASSO * 3, "alvo", "Usuário", "texto", GestaoController.USUARIO)
                .no("senha", "digitar", "Senha", 0, PASSO * 4, "alvo", "Senha", "texto", GestaoController.SENHA, "secreto", true)
                .no("entrar", "clicar", "Entrar", 0, PASSO * 5, "alvo", "Entrar")
                .no("cada", "para_cada", "Para cada cliente", 0, PASSO * 6, "lista", "{{clientes}}", "variavel", "cliente", "aoFalhar", "continuar")
                .no("form", "abrir_pagina", "Abrir cadastro", CORPO, PASSO * 6, "url", "/sistemas/gestao/clientes/novo")
                .no("nome", "digitar", "Nome", CORPO, PASSO * 7, "alvo", "Nome / Razão social", "texto", "{{cliente.Nome}}")
                .no("doc", "digitar", "CPF/CNPJ", CORPO, PASSO * 8, "alvo", "CPF/CNPJ", "texto", "{{cliente.CPF/CNPJ}}")
                .no("email", "digitar", "E-mail", CORPO, PASSO * 9, "alvo", "E-mail", "texto", "{{cliente.E-mail}}")
                .no("fone", "digitar", "Telefone", CORPO, PASSO * 10, "alvo", "Telefone", "texto", "{{cliente.Telefone}}")
                .no("cidade", "digitar", "Cidade", CORPO, PASSO * 11, "alvo", "Cidade", "texto", "{{cliente.Cidade}}")
                .no("uf", "selecionar", "UF", CORPO, PASSO * 12, "alvo", "UF", "opcao", "{{cliente.UF}}")
                .no("salvar", "clicar", "Salvar", CORPO, PASSO * 13, "alvo", "Salvar")
                .no("conferir", "conferir", "Conferir se cadastrou", CORPO, PASSO * 14, "sucesso", ".alerta-sucesso", "erro", ".alerta-erro", "segundos", 10)
                .no("codigo", "ler_texto", "Ler código do cliente", CORPO, PASSO * 15, "alvo", "#codigo", "variavel", "codigo")
                .no("anotar", "guardar_linha", "Anotar cadastrado", CORPO, PASSO * 16, "lista", "cadastrados",
                        "colunas", "Código = {{codigo}}\nNome = {{cliente.Nome}}\nCPF/CNPJ = {{cliente.CPF/CNPJ}}\nCidade = {{cliente.Cidade}}/{{cliente.UF}}")
                .no("relatorio", "gravar_planilha", "Gerar planilha de cadastrados", 0, PASSO * 7, "lista", "{{cadastrados}}", "nome", "clientes-cadastrados-{{data}}.xlsx")
                .cadeia("inicio", "planilha", "login", "usuario", "senha", "entrar", "cada")
                .liga("cada", "form", "cada")
                .cadeia("form", "nome", "doc", "email", "fone", "cidade", "uf", "salvar", "conferir", "codigo", "anotar")
                .liga("cada", "relatorio", "fim");
        return new Modelo("cadastrar-clientes", "Cadastrar clientes da planilha no sistema",
                "Lê a planilha de clientes novos e cadastra um por um no sistema de gestão. Os que o sistema recusar "
                        + "(CPF inválido, já cadastrado) ficam marcados para corrigir e reprocessar.",
                "Cadastro", 3, d.fluxo());
    }

    static Modelo baixarPedidos() {
        var d = new Desenho()
                .no("inicio", "gatilho", "Dias úteis às 7h30", 0, 0, "tipo", "AGENDADO", "frequencia", "dias_uteis", "hora", "07:30")
                .no("login", "abrir_pagina", "Abrir portal Horizonte", 0, PASSO, "url", "/sistemas/horizonte/login")
                .no("email", "digitar", "E-mail", 0, PASSO * 2, "alvo", "E-mail", "texto", PortalHorizonteController.EMAIL)
                .no("senha", "digitar", "Senha", 0, PASSO * 3, "alvo", "Senha", "texto", PortalHorizonteController.SENHA, "secreto", true)
                .no("entrar", "clicar", "Entrar", 0, PASSO * 4, "alvo", "Entrar")
                .no("status", "selecionar", "Filtrar pedidos novos", 0, PASSO * 5, "alvo", "Status", "opcao", "Novo")
                .no("filtrar", "clicar", "Filtrar", 0, PASSO * 6, "alvo", "Filtrar")
                .no("tabela", "extrair_tabela", "Copiar pedidos novos", 0, PASSO * 7, "alvo", "#pedidos", "proximaPagina", "Próxima ›", "variavel", "pedidos")
                .no("tem", "se", "Tem pedido novo?", 0, PASSO * 8, "valor", "{{pedidos}}", "operador", "preenchido")
                .no("planilha", "gravar_planilha", "Gerar planilha para o estoque", 0, PASSO * 9.3, "lista", "{{pedidos}}", "nome", "pedidos-novos-{{data}}.xlsx")
                .no("cada", "para_cada", "Para cada pedido", 0, PASSO * 10.3, "lista", "{{pedidos}}", "variavel", "pedido", "aoFalhar", "continuar")
                .no("abrir", "abrir_pagina", "Abrir pedido", CORPO, PASSO * 10.3, "url", "/sistemas/horizonte/pedidos/{{pedido.Pedido}}")
                .no("confirmar", "clicar", "Confirmar recebimento", CORPO, PASSO * 11.3, "alvo", "Confirmar recebimento")
                .no("conferir", "conferir", "Conferir confirmação", CORPO, PASSO * 12.3, "sucesso", "#aviso-sucesso", "erro", "#aviso-erro", "segundos", 10)
                .no("print", "tirar_print", "Comprovante", CORPO, PASSO * 13.3, "descricao", "Pedido {{pedido.Pedido}} confirmado")
                .no("nada", "definir", "Sem pedidos hoje", CORPO, PASSO * 8, "variavel", "aviso", "valor", "Nenhum pedido novo")
                .cadeia("inicio", "login", "email", "senha", "entrar", "status", "filtrar", "tabela", "tem")
                .liga("tem", "planilha", "sim")
                .liga("tem", "nada", "nao")
                .cadeia("planilha", "cada")
                .liga("cada", "abrir", "cada")
                .cadeia("abrir", "confirmar", "conferir", "print");
        return new Modelo("baixar-pedidos", "Baixar pedidos novos do fornecedor",
                "Todo dia útil entra no portal do fornecedor, copia os pedidos novos (todas as páginas), gera a planilha "
                        + "para o estoque e confirma o recebimento de cada um, guardando o comprovante.",
                "Compras", 4, d.fluxo());
    }

    static Modelo consultarPedidos() {
        var d = new Desenho()
                .no("inicio", "gatilho", "Quando eu mandar", 0, 0, "tipo", "MANUAL")
                .no("planilha", "ler_planilha", "Ler pedidos a acompanhar", 0, PASSO, "arquivo", "pedidos-acompanhar.xlsx", "variavel", "pedidos")
                .no("login", "abrir_pagina", "Abrir portal Horizonte", 0, PASSO * 2, "url", "/sistemas/horizonte/login")
                .no("email", "digitar", "E-mail", 0, PASSO * 3, "alvo", "E-mail", "texto", PortalHorizonteController.EMAIL)
                .no("senha", "digitar", "Senha", 0, PASSO * 4, "alvo", "Senha", "texto", PortalHorizonteController.SENHA, "secreto", true)
                .no("entrar", "clicar", "Entrar", 0, PASSO * 5, "alvo", "Entrar")
                .no("cada", "para_cada", "Para cada pedido", 0, PASSO * 6, "lista", "{{pedidos}}", "variavel", "pedido", "aoFalhar", "continuar")
                .no("abrir", "abrir_pagina", "Abrir pedido", CORPO, PASSO * 6, "url", "/sistemas/horizonte/pedidos/{{pedido.Pedido}}")
                .no("existe", "conferir", "Pedido existe?", CORPO, PASSO * 7, "sucesso", "#status", "erro", "#aviso-erro", "segundos", 8)
                .no("status", "ler_texto", "Ler status", CORPO, PASSO * 8, "alvo", "#status", "variavel", "status")
                .no("previsao", "ler_texto", "Ler previsão", CORPO, PASSO * 9, "alvo", "#previsao", "variavel", "previsao")
                .no("rastreio", "ler_texto", "Ler rastreio", CORPO, PASSO * 10, "alvo", "#rastreio", "variavel", "rastreio")
                .no("cancelado", "se", "Foi cancelado?", CORPO, PASSO * 11, "valor", "{{status}}", "operador", "igual", "comparar", "Cancelado")
                .no("alerta", "guardar_linha", "Anotar com alerta", CORPO - 170, PASSO * 12.3, "lista", "situacao",
                        "colunas", "Pedido = {{pedido.Pedido}}\nLoja = {{pedido.Loja}}\nStatus = {{status}}\nPrevisão = —\nRastreio = —\nAtenção = Pedido cancelado pelo fornecedor: refazer compra")
                .no("normal", "guardar_linha", "Anotar situação", CORPO + 170, PASSO * 12.3, "lista", "situacao",
                        "colunas", "Pedido = {{pedido.Pedido}}\nLoja = {{pedido.Loja}}\nStatus = {{status}}\nPrevisão = {{previsao}}\nRastreio = {{rastreio}}\nAtenção = ")
                .no("relatorio", "gravar_planilha", "Gerar planilha de situação", 0, PASSO * 7, "lista", "{{situacao}}", "nome", "situacao-pedidos-{{data}}.xlsx")
                .cadeia("inicio", "planilha", "login", "email", "senha", "entrar", "cada")
                .liga("cada", "abrir", "cada")
                .cadeia("abrir", "existe", "status", "previsao", "rastreio", "cancelado")
                .liga("cancelado", "alerta", "sim")
                .liga("cancelado", "normal", "nao")
                .liga("cada", "relatorio", "fim");
        return new Modelo("consultar-pedidos", "Consultar situação dos pedidos",
                "Para cada pedido da planilha, entra no portal, lê status, previsão e rastreio, destaca os cancelados "
                        + "e devolve uma planilha atualizada.",
                "Compras", 2, d.fluxo());
    }

    static Modelo clienteDoSite() {
        var d = new Desenho()
                .no("inicio", "gatilho", "Quando o site avisar", 0, 0, "tipo", "WEBHOOK")
                .no("login", "abrir_pagina", "Abrir o SIG Prisma", 0, PASSO, "url", "/sistemas/gestao/login")
                .no("usuario", "digitar", "Usuário", 0, PASSO * 2, "alvo", "Usuário", "texto", GestaoController.USUARIO)
                .no("senha", "digitar", "Senha", 0, PASSO * 3, "alvo", "Senha", "texto", GestaoController.SENHA, "secreto", true)
                .no("entrar", "clicar", "Entrar", 0, PASSO * 4, "alvo", "Entrar")
                .no("form", "abrir_pagina", "Abrir cadastro", 0, PASSO * 5, "url", "/sistemas/gestao/clientes/novo")
                .no("nome", "digitar", "Nome", 0, PASSO * 6, "alvo", "Nome / Razão social", "texto", "{{entrada.nome}}")
                .no("doc", "digitar", "CPF/CNPJ", 0, PASSO * 7, "alvo", "CPF/CNPJ", "texto", "{{entrada.documento}}")
                .no("email", "digitar", "E-mail", 0, PASSO * 8, "alvo", "E-mail", "texto", "{{entrada.email}}")
                .no("fone", "digitar", "Telefone", 0, PASSO * 9, "alvo", "Telefone", "texto", "{{entrada.telefone}}")
                .no("cidade", "digitar", "Cidade", 0, PASSO * 10, "alvo", "Cidade", "texto", "{{entrada.cidade}}")
                .no("uf", "selecionar", "UF", 0, PASSO * 11, "alvo", "UF", "opcao", "{{entrada.uf}}")
                .no("salvar", "clicar", "Salvar", 0, PASSO * 12, "alvo", "Salvar")
                .no("conferir", "conferir", "Conferir se cadastrou", 0, PASSO * 13, "sucesso", ".alerta-sucesso", "erro", ".alerta-erro", "segundos", 10)
                .cadeia("inicio", "login", "usuario", "senha", "entrar", "form", "nome", "doc", "email", "fone", "cidade", "uf", "salvar", "conferir");
        return new Modelo("cliente-do-site", "Cadastrar cliente que veio do site",
                "Quando alguém se cadastra no site ou na loja virtual, o site chama o endereço do robô e ele cadastra "
                        + "o cliente no sistema de gestão, que não tem API.",
                "Cadastro", 3, d.fluxo());
    }

    public static Map<String, Modelo> porId() {
        var mapa = new LinkedHashMap<String, Modelo>();
        todos().forEach(m -> mapa.put(m.id(), m));
        return mapa;
    }
}
