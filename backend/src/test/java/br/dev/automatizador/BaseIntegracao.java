package br.dev.automatizador;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import br.dev.automatizador.execucao.Trabalhador;
import br.dev.automatizador.robo.DadosIniciais;
import br.dev.automatizador.sistemas.GestaoController;

/** Sobe a aplicação inteira numa porta fixa: o navegador do robô acessa os sistemas de verdade. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT)
@ActiveProfiles("teste")
public abstract class BaseIntegracao {

    @Autowired
    protected JdbcTemplate jdbc;
    @Autowired
    protected TestRestTemplate http;
    @Autowired
    protected Trabalhador trabalhador;
    @Autowired
    protected DadosIniciais dadosIniciais;
    @Autowired
    protected GestaoController gestao;

    @BeforeEach
    void limpar() throws Exception {
        jdbc.execute("TRUNCATE robo, execucao, item_execucao, passo, print_passo, arquivo RESTART IDENTITY CASCADE");
        jdbc.execute("SELECT semear_sistemas()");
        gestao.definirInstabilidade(0);
        dadosIniciais.run(null);
    }

    protected Long roboPorNome(String trecho) {
        return jdbc.queryForObject("SELECT id FROM robo WHERE nome ILIKE ?", Long.class, "%" + trecho + "%");
    }
}
