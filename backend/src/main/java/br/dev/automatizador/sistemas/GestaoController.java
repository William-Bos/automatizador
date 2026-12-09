package br.dev.automatizador.sistemas;

import java.sql.Timestamp;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import br.dev.automatizador.config.Propriedades;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Sistema de gestão antigo (SIG Prisma, fictício), sem API: cadastro de clientes só pela tela.
 * Valida CPF/CNPJ, e-mail e duplicidade, e às vezes fica fora do ar, como os sistemas reais.
 */
@Controller
@RequestMapping("/sistemas/gestao")
public class GestaoController {

    public static final String USUARIO = "robo";
    public static final String SENHA = "prisma@2026";
    private static final String SESSAO = "gestaoUsuario";
    public static final List<String> UFS = List.of("AC", "AL", "AP", "AM", "BA", "CE", "DF", "ES", "GO", "MA", "MT", "MS",
            "MG", "PA", "PB", "PR", "PE", "PI", "RJ", "RN", "RS", "RO", "RR", "SC", "SP", "SE", "TO");

    private final JdbcTemplate jdbc;
    private final Clock relogio;
    private final Propriedades propriedades;
    private final Random aleatorio = new Random();
    private volatile double instabilidade;

    public GestaoController(JdbcTemplate jdbc, Clock relogio, Propriedades propriedades) {
        this.jdbc = jdbc;
        this.relogio = relogio;
        this.propriedades = propriedades;
        this.instabilidade = propriedades.gestaoInstabilidade();
    }

    /** Usado nos testes para deixar o sistema estável ou sempre fora do ar. */
    public void definirInstabilidade(double chance) {
        this.instabilidade = chance;
    }

    public double instabilidadePadrao() {
        return propriedades.gestaoInstabilidade();
    }

    private boolean logado(HttpSession sessao) {
        return sessao.getAttribute(SESSAO) != null;
    }

    @GetMapping({"", "/", "/login"})
    public String login(HttpSession sessao) {
        return logado(sessao) ? "redirect:/sistemas/gestao/menu" : "gestao/login";
    }

    @PostMapping("/login")
    public String entrar(@RequestParam String usuario, @RequestParam String senha, HttpSession sessao, Model model) {
        if (USUARIO.equalsIgnoreCase(usuario.trim()) && SENHA.equals(senha)) {
            sessao.setAttribute(SESSAO, usuario.trim().toLowerCase());
            return "redirect:/sistemas/gestao/menu";
        }
        model.addAttribute("erro", "Usuário ou senha inválidos.");
        return "gestao/login";
    }

    @GetMapping("/sair")
    public String sair(HttpSession sessao) {
        sessao.removeAttribute(SESSAO);
        return "redirect:/sistemas/gestao/login";
    }

    @GetMapping("/menu")
    public String menu(HttpSession sessao, Model model) {
        if (!logado(sessao)) {
            return "redirect:/sistemas/gestao/login";
        }
        model.addAttribute("usuario", sessao.getAttribute(SESSAO));
        model.addAttribute("totalClientes", jdbc.queryForObject("SELECT count(*) FROM gestao_cliente", Integer.class));
        return "gestao/menu";
    }

    @GetMapping("/clientes")
    public String clientes(@RequestParam(defaultValue = "") String busca, HttpSession sessao, Model model) {
        if (!logado(sessao)) {
            return "redirect:/sistemas/gestao/login";
        }
        var termo = "%" + busca.trim().toLowerCase() + "%";
        var linhas = jdbc.queryForList("""
                SELECT codigo, nome, documento, email, telefone, cidade, uf FROM gestao_cliente
                WHERE lower(nome) LIKE ? OR documento LIKE ? OR codigo ILIKE ?
                ORDER BY id DESC LIMIT 200""", termo, termo, termo);
        model.addAttribute("clientes", linhas);
        model.addAttribute("busca", busca);
        model.addAttribute("usuario", sessao.getAttribute(SESSAO));
        return "gestao/clientes";
    }

    @GetMapping("/clientes/novo")
    public String novo(HttpSession sessao, Model model, HttpServletResponse resposta) {
        if (!logado(sessao)) {
            return "redirect:/sistemas/gestao/login";
        }
        if (aleatorio.nextDouble() < instabilidade) {
            resposta.setStatus(HttpStatus.SERVICE_UNAVAILABLE.value());
            return "gestao/indisponivel";
        }
        model.addAttribute("ufs", UFS);
        model.addAttribute("usuario", sessao.getAttribute(SESSAO));
        model.addAttribute("form", Map.of());
        return "gestao/novo";
    }

    @PostMapping("/clientes/novo")
    public String salvar(@RequestParam Map<String, String> form, HttpSession sessao, Model model) {
        if (!logado(sessao)) {
            return "redirect:/sistemas/gestao/login";
        }
        model.addAttribute("ufs", UFS);
        model.addAttribute("usuario", sessao.getAttribute(SESSAO));
        model.addAttribute("form", form);
        var erro = validar(form);
        if (erro != null) {
            model.addAttribute("erro", erro);
            return "gestao/novo";
        }
        var documento = Documentos.formatar(form.get("documento"));
        Integer proximo = jdbc.queryForObject("SELECT coalesce(max(substring(codigo from 3)::int), 100) + 1 FROM gestao_cliente", Integer.class);
        var codigo = "C-%06d".formatted(proximo);
        jdbc.update("""
                INSERT INTO gestao_cliente (codigo, nome, documento, email, telefone, cidade, uf, criado_em)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)""",
                codigo, form.get("nome").trim(), documento, form.get("email").trim().toLowerCase(),
                form.get("telefone").trim(), form.get("cidade").trim(), form.get("uf"), Timestamp.from(relogio.instant()));
        model.addAttribute("codigo", codigo);
        model.addAttribute("nomeSalvo", form.get("nome").trim());
        model.addAttribute("form", Map.of());
        return "gestao/novo";
    }

    private String validar(Map<String, String> form) {
        var campos = new LinkedHashMap<String, String>();
        campos.put("nome", "Nome / Razão social");
        campos.put("documento", "CPF/CNPJ");
        campos.put("email", "E-mail");
        campos.put("telefone", "Telefone");
        campos.put("cidade", "Cidade");
        campos.put("uf", "UF");
        for (var c : campos.entrySet()) {
            if (form.getOrDefault(c.getKey(), "").isBlank()) {
                return "Campo obrigatório não preenchido: " + c.getValue() + ".";
            }
        }
        if (!Documentos.valido(form.get("documento"))) {
            return "CPF/CNPJ inválido: " + form.get("documento").trim() + ".";
        }
        if (!form.get("email").trim().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            return "E-mail inválido: " + form.get("email").trim() + ".";
        }
        if (!UFS.contains(form.get("uf"))) {
            return "UF inválida.";
        }
        var existente = jdbc.queryForList("SELECT codigo FROM gestao_cliente WHERE documento = ?", Documentos.formatar(form.get("documento")));
        if (!existente.isEmpty()) {
            return "CPF/CNPJ já cadastrado (cliente " + existente.getFirst().get("codigo") + ").";
        }
        return null;
    }
}
