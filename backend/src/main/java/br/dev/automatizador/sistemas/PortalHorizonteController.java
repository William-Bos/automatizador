package br.dev.automatizador.sistemas;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.dev.automatizador.config.Propriedades;
import jakarta.servlet.http.HttpSession;

/**
 * Portal B2B de um fornecedor (Distribuidora Horizonte, fictícia): a loja entra com login, vê pedidos,
 * exporta CSV e confirma recebimento. É o tipo de site sem API onde um robô economiza horas.
 */
@Controller
@RequestMapping("/sistemas/horizonte")
public class PortalHorizonteController {

    public static final String EMAIL = "compras@mercadoaurora.com.br";
    public static final String SENHA = "horizonte2026";
    private static final String SESSAO = "horizonteUsuario";
    private static final int POR_PAGINA = 10;
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final List<String> STATUS = List.of("Novo", "Em separação", "Enviado", "Entregue", "Cancelado");
    private static final List<String> LOJAS = List.of("Mercadinho Bom Preço", "Empório Santa Luzia", "Casa do Norte Paulista",
            "Super Econômico Vila Nova", "Armazém do Centro", "Quitanda Jardim das Flores", "Mercado Família Rocha",
            "Conveniência Ponto Certo");

    private final JdbcTemplate jdbc;
    private final Clock relogio;
    private final ZoneId fuso;
    private final Random aleatorio = new Random();

    public PortalHorizonteController(JdbcTemplate jdbc, Clock relogio, Propriedades propriedades) {
        this.jdbc = jdbc;
        this.relogio = relogio;
        this.fuso = propriedades.fuso();
    }

    public record Pedido(String numero, String emitido, String loja, int itens, String valor, String status,
                         String previsao, String rastreio) {
    }

    private Pedido mapear(Map<String, Object> r) {
        var emitido = ((java.sql.Timestamp) r.get("emitido_em")).toInstant().atZone(fuso);
        var previsao = r.get("previsao") == null ? "" : ((java.sql.Date) r.get("previsao")).toLocalDate().format(DATA);
        return new Pedido((String) r.get("numero"), emitido.format(DATA_HORA), (String) r.get("loja"),
                ((Number) r.get("itens")).intValue(), moeda((BigDecimal) r.get("valor")), (String) r.get("status"),
                previsao, r.get("rastreio") == null ? "" : (String) r.get("rastreio"));
    }

    static String moeda(BigDecimal valor) {
        return java.text.NumberFormat.getCurrencyInstance(Locale.of("pt", "BR")).format(valor).replace(' ', ' ');
    }

    private boolean logado(HttpSession sessao) {
        return sessao.getAttribute(SESSAO) != null;
    }

    @GetMapping({"", "/", "/login"})
    public String login(HttpSession sessao) {
        return logado(sessao) ? "redirect:/sistemas/horizonte/pedidos" : "portal/login";
    }

    @PostMapping("/login")
    public String entrar(@RequestParam String email, @RequestParam String senha, HttpSession sessao, Model model) {
        if (EMAIL.equalsIgnoreCase(email.trim()) && SENHA.equals(senha)) {
            sessao.setAttribute(SESSAO, email.trim());
            return "redirect:/sistemas/horizonte/pedidos";
        }
        model.addAttribute("erro", "E-mail ou senha incorretos.");
        model.addAttribute("email", email);
        return "portal/login";
    }

    @GetMapping("/sair")
    public String sair(HttpSession sessao) {
        sessao.removeAttribute(SESSAO);
        return "redirect:/sistemas/horizonte/login";
    }

    @GetMapping("/pedidos")
    public String pedidos(@RequestParam(defaultValue = "") String status, @RequestParam(defaultValue = "1") int pagina,
                          HttpSession sessao, Model model) {
        if (!logado(sessao)) {
            return "redirect:/sistemas/horizonte/login";
        }
        var filtro = STATUS.contains(status) ? status : "";
        int total = filtro.isEmpty()
                ? jdbc.queryForObject("SELECT count(*) FROM portal_pedido", Integer.class)
                : jdbc.queryForObject("SELECT count(*) FROM portal_pedido WHERE status = ?", Integer.class, filtro);
        int paginas = Math.max(1, (total + POR_PAGINA - 1) / POR_PAGINA);
        int atual = Math.max(1, Math.min(pagina, paginas));
        var sql = "SELECT * FROM portal_pedido " + (filtro.isEmpty() ? "" : "WHERE status = ? ")
                + "ORDER BY emitido_em DESC LIMIT " + POR_PAGINA + " OFFSET " + (atual - 1) * POR_PAGINA;
        var linhas = filtro.isEmpty() ? jdbc.queryForList(sql) : jdbc.queryForList(sql, filtro);
        model.addAttribute("pedidos", linhas.stream().map(this::mapear).toList());
        model.addAttribute("status", filtro);
        model.addAttribute("opcoes", STATUS);
        model.addAttribute("pagina", atual);
        model.addAttribute("paginas", paginas);
        model.addAttribute("total", total);
        model.addAttribute("novos", jdbc.queryForObject("SELECT count(*) FROM portal_pedido WHERE status = 'Novo'", Integer.class));
        model.addAttribute("usuario", sessao.getAttribute(SESSAO));
        return "portal/pedidos";
    }

    @GetMapping("/pedidos/{numero}")
    public String pedido(@PathVariable String numero, HttpSession sessao, Model model) {
        if (!logado(sessao)) {
            return "redirect:/sistemas/horizonte/login";
        }
        var linhas = jdbc.queryForList("SELECT * FROM portal_pedido WHERE numero = ?", numero.trim().toUpperCase());
        if (linhas.isEmpty()) {
            model.addAttribute("numero", numero);
            model.addAttribute("usuario", sessao.getAttribute(SESSAO));
            return "portal/nao-encontrado";
        }
        model.addAttribute("pedido", mapear(linhas.getFirst()));
        model.addAttribute("usuario", sessao.getAttribute(SESSAO));
        return "portal/pedido";
    }

    @PostMapping("/pedidos/{numero}/confirmar")
    public String confirmar(@PathVariable String numero, HttpSession sessao, RedirectAttributes redirecionar) {
        if (!logado(sessao)) {
            return "redirect:/sistemas/horizonte/login";
        }
        int alterados = jdbc.update("UPDATE portal_pedido SET status = 'Em separação' WHERE numero = ? AND status = 'Novo'", numero);
        if (alterados == 1) {
            redirecionar.addFlashAttribute("sucesso", "Recebimento do pedido " + numero + " confirmado. O pedido foi para separação.");
        } else {
            redirecionar.addFlashAttribute("erro", "O pedido " + numero + " não está aguardando confirmação.");
        }
        return "redirect:/sistemas/horizonte/pedidos/" + numero;
    }

    @GetMapping("/pedidos/exportar")
    public ResponseEntity<byte[]> exportar(@RequestParam(defaultValue = "") String status, HttpSession sessao) {
        if (!logado(sessao)) {
            return ResponseEntity.status(302).header(HttpHeaders.LOCATION, "/sistemas/horizonte/login").build();
        }
        var filtro = STATUS.contains(status) ? status : "";
        var linhas = filtro.isEmpty()
                ? jdbc.queryForList("SELECT * FROM portal_pedido ORDER BY emitido_em DESC")
                : jdbc.queryForList("SELECT * FROM portal_pedido WHERE status = ? ORDER BY emitido_em DESC", filtro);
        var csv = new StringBuilder("﻿Pedido;Emissão;Loja;Itens;Valor;Status;Previsão;Rastreio\n");
        for (var r : linhas) {
            var p = mapear(r);
            csv.append(String.join(";", p.numero(), p.emitido(), p.loja(), String.valueOf(p.itens()), p.valor(),
                    p.status(), p.previsao(), p.rastreio())).append('\n');
        }
        var nome = "pedidos-horizonte-" + LocalDate.now(relogio.withZone(fuso)) + ".csv";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(nome).build().toString())
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(csv.toString().getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Pedidos chegam ao longo do dia e os antigos andam (separação → enviado → entregue),
     * para o portal estar sempre vivo quando o robô entra.
     */
    @Scheduled(cron = "0 0 7-19/2 * * *", zone = "America/Sao_Paulo")
    @Transactional
    public void movimentar() {
        var agora = Instant.now(relogio);
        jdbc.update("UPDATE portal_pedido SET status = 'Entregue' WHERE status = 'Enviado' AND emitido_em < ?",
                java.sql.Timestamp.from(agora.minusSeconds(3 * 86400)));
        jdbc.update("""
                UPDATE portal_pedido SET status = 'Enviado', rastreio = 'BR' || (800000 + id * 37) || 'HZ'
                WHERE status = 'Em separação' AND emitido_em < ?""", java.sql.Timestamp.from(agora.minusSeconds(86400)));
        int novos = 1 + aleatorio.nextInt(3);
        for (int i = 0; i < novos; i++) {
            Integer ultimo = jdbc.queryForObject("SELECT coalesce(max(substring(numero from 4)::int), 10200) FROM portal_pedido", Integer.class);
            var emitido = agora.minusSeconds(aleatorio.nextInt(5400));
            jdbc.update("INSERT INTO portal_pedido (numero, emitido_em, loja, itens, valor, status, previsao) VALUES (?, ?, ?, ?, ?, 'Novo', ?)",
                    "HZ-" + (ultimo + 1), java.sql.Timestamp.from(emitido), LOJAS.get(aleatorio.nextInt(LOJAS.size())),
                    3 + aleatorio.nextInt(18), BigDecimal.valueOf(18000 + aleatorio.nextInt(240000), 2),
                    java.sql.Date.valueOf(LocalDate.ofInstant(emitido, fuso).plusDays(4)));
        }
        // mantém o portal com tamanho razoável
        jdbc.update("DELETE FROM portal_pedido WHERE id IN (SELECT id FROM portal_pedido ORDER BY emitido_em DESC OFFSET 120)");
    }

    public static List<String> status() {
        return new ArrayList<>(STATUS);
    }
}
