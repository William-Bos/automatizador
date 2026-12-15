package br.dev.automatizador.robo;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import br.dev.automatizador.arquivo.Arquivo;
import br.dev.automatizador.arquivo.ArquivoRepository;
import br.dev.automatizador.arquivo.Planilhas;
import br.dev.automatizador.arquivo.ServicoArquivos;

/** No primeiro uso, cria os robôs dos modelos prontos e as planilhas de entrada que eles leem. */
@Component
@Order(1)
public class DadosIniciais implements ApplicationRunner {

    public static final String PLANILHA_CLIENTES = "clientes-novos.xlsx";
    public static final String PLANILHA_PEDIDOS = "pedidos-acompanhar.xlsx";

    private final RoboRepository robos;
    private final ServicoRobos servicoRobos;
    private final ArquivoRepository arquivos;
    private final ServicoArquivos servicoArquivos;

    public DadosIniciais(RoboRepository robos, ServicoRobos servicoRobos, ArquivoRepository arquivos, ServicoArquivos servicoArquivos) {
        this.robos = robos;
        this.servicoRobos = servicoRobos;
        this.arquivos = arquivos;
        this.servicoArquivos = servicoArquivos;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (robos.count() == 0) {
            for (var m : ModelosProntos.todos()) {
                servicoRobos.criar(new ServicoRobos.DadosRobo(m.nome(), m.descricao(), m.fluxo(), m.minutosPorItem()));
            }
        }
        garantirPlanilhas();
    }

    public void garantirPlanilhas() {
        if (arquivos.findFirstByNomeIgnoreCaseOrderByCriadoEmDescIdDesc(PLANILHA_CLIENTES).isEmpty()) {
            servicoArquivos.salvar(PLANILHA_CLIENTES, Planilhas.TIPO_XLSX, Planilhas.gravar(PLANILHA_CLIENTES, clientesNovos()), Arquivo.ENTRADA, null);
        }
        if (arquivos.findFirstByNomeIgnoreCaseOrderByCriadoEmDescIdDesc(PLANILHA_PEDIDOS).isEmpty()) {
            servicoArquivos.salvar(PLANILHA_PEDIDOS, Planilhas.TIPO_XLSX, Planilhas.gravar(PLANILHA_PEDIDOS, pedidosAcompanhar()), Arquivo.ENTRADA, null);
        }
    }

    private static final String[][] CLIENTES = {
            {"Ana Paula Moreira", "Ribeirão Preto", "SP"}, {"Distribuidora Vale Verde Ltda", "Uberlândia", "MG"},
            {"Carlos Eduardo Lima", "Londrina", "PR"}, {"Restaurante Sabor da Serra ME", "Petrópolis", "RJ"},
            {"Juliana Costa Ribeiro", "Joinville", "SC"}, {"Auto Peças Estrela do Sul", "Caxias do Sul", "RS"},
            {"Fernanda Alves Souza", "Sorocaba", "SP"}, {"Lanchonete Ponto Doce", "Goiânia", "GO"},
            {"Roberto Nunes Pereira", "Salvador", "BA"}, {"Farmácia Vida Plena", "Recife", "PE"},
            {"Patrícia Gomes Duarte", "Fortaleza", "CE"}, {"Construtora Alicerce Forte", "Campo Grande", "MS"},
            {"Lucas Martins Rocha", "Santos", "SP"}, {"Pet Shop Amigo Fiel", "Curitiba", "PR"},
            {"Mariana Teixeira Lopes", "Vitória", "ES"}, {"Gráfica Traço Fino", "Belo Horizonte", "MG"},
            {"Diego Fernandes Araújo", "Natal", "RN"}, {"Salão Beleza Pura", "Florianópolis", "SC"},
    };

    /** 18 clientes: a maioria certa e alguns com erro, como numa planilha real (CPF errado, e-mail sem @, repetido). */
    static List<Map<String, Object>> clientesNovos() {
        var aleatorio = new Random(42);
        var linhas = new ArrayList<Map<String, Object>>();
        for (int i = 0; i < CLIENTES.length; i++) {
            var c = CLIENTES[i];
            boolean empresa = c[0].matches(".*(Ltda|ME|Shop|Farmácia|Gráfica|Salão|Construtora|Lanchonete|Auto Peças|Restaurante).*");
            var documento = empresa ? cnpj(aleatorio) : cpf(aleatorio);
            var email = email(c[0]);
            if (i == 4) {
                documento = "123.456.789-00"; // dígito verificador errado
            }
            if (i == 9) {
                email = "contato.vidaplena.com.br"; // sem @
            }
            if (i == 13) {
                documento = "529.982.247-25"; // já cadastrado no sistema
            }
            var linha = new LinkedHashMap<String, Object>();
            linha.put("Nome", c[0]);
            linha.put("CPF/CNPJ", documento);
            linha.put("E-mail", email);
            linha.put("Telefone", "(%02d) 9%04d-%04d".formatted(11 + aleatorio.nextInt(80), 1000 + aleatorio.nextInt(9000), aleatorio.nextInt(10000)));
            linha.put("Cidade", c[1]);
            linha.put("UF", c[2]);
            linhas.add(linha);
        }
        return linhas;
    }

    static List<Map<String, Object>> pedidosAcompanhar() {
        var linhas = new ArrayList<Map<String, Object>>();
        int[] numeros = {10205, 10211, 10218, 10219, 10222, 10228, 10229, 10231, 10233, 10199};
        String[] lojas = {"Loja Centro", "Loja Jardim", "Loja Centro", "Loja Vila Nova", "Loja Jardim",
                "Loja Centro", "Loja Vila Nova", "Loja Centro", "Loja Jardim", "Loja Vila Nova"};
        for (int i = 0; i < numeros.length; i++) {
            var linha = new LinkedHashMap<String, Object>();
            linha.put("Pedido", "HZ-" + numeros[i]);
            linha.put("Loja", lojas[i]);
            linhas.add(linha);
        }
        return linhas;
    }

    private static String email(String nome) {
        var base = java.text.Normalizer.normalize(nome, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase()
                .replaceAll("\\b(ltda|me)\\b", "").trim().replaceAll("[^a-z]+", ".");
        var partes = base.split("\\.");
        return partes.length >= 2 ? partes[0] + "." + partes[partes.length - 1] + "@email.com.br" : base + "@email.com.br";
    }

    static String cpf(Random r) {
        int[] d = new int[11];
        for (int i = 0; i < 9; i++) {
            d[i] = r.nextInt(10);
        }
        for (int t = 9; t < 11; t++) {
            int soma = 0;
            for (int i = 0; i < t; i++) {
                soma += d[i] * (t + 1 - i);
            }
            d[t] = (soma * 10) % 11 % 10;
        }
        var s = new StringBuilder();
        for (int x : d) {
            s.append(x);
        }
        return s.toString().replaceFirst("(\\d{3})(\\d{3})(\\d{3})(\\d{2})", "$1.$2.$3-$4");
    }

    static String cnpj(Random r) {
        int[] d = new int[14];
        for (int i = 0; i < 8; i++) {
            d[i] = r.nextInt(10);
        }
        d[8] = 0; d[9] = 0; d[10] = 0; d[11] = 1;
        int[] p1 = {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
        int[] p2 = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
        d[12] = dv(d, p1);
        d[13] = dv(d, p2);
        var s = new StringBuilder();
        for (int x : d) {
            s.append(x);
        }
        return s.toString().replaceFirst("(\\d{2})(\\d{3})(\\d{3})(\\d{4})(\\d{2})", "$1.$2.$3/$4-$5");
    }

    private static int dv(int[] d, int[] pesos) {
        int soma = 0;
        for (int i = 0; i < pesos.length; i++) {
            soma += d[i] * pesos[i];
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }
}
