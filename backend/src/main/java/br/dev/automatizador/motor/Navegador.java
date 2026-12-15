package br.dev.automatizador.motor;

import java.util.List;
import java.util.regex.Pattern;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.ScreenshotType;

/**
 * Navegador Chromium do robô. Só abre quando um bloco de navegador precisa dele e fecha no fim da execução.
 */
public class Navegador implements AutoCloseable {

    public static final double TEMPO_LIMITE_MS = 10_000;
    private static final Pattern PARECE_CSS = Pattern.compile("^([#.\\[]|//|css=|xpath=|text=|[a-z][a-z0-9]*[\\[#.:>]).*");

    private final boolean visivel;
    private Playwright playwright;
    private Browser browser;
    private BrowserContext contexto;
    private Page pagina;

    public Navegador(boolean visivel) {
        this.visivel = visivel;
    }

    public boolean aberto() {
        return pagina != null;
    }

    public Page pagina() {
        if (pagina == null) {
            playwright = Playwright.create();
            browser = playwright.chromium().launch(new BrowserType.LaunchOptions()
                    .setHeadless(!visivel)
                    .setArgs(List.of("--no-sandbox", "--disable-dev-shm-usage")));
            contexto = browser.newContext(new Browser.NewContextOptions()
                    .setViewportSize(1280, 760)
                    .setLocale("pt-BR")
                    .setTimezoneId("America/Sao_Paulo")
                    .setAcceptDownloads(true));
            contexto.setDefaultTimeout(TEMPO_LIMITE_MS);
            pagina = contexto.newPage();
        }
        return pagina;
    }

    /**
     * Acha um elemento pelo que uma pessoa vê na tela (rótulo do campo, texto do botão ou do link, placeholder)
     * ou por seletor CSS, para quem preferir.
     */
    public Locator localizar(String alvo) {
        long limite = System.currentTimeMillis() + (long) TEMPO_LIMITE_MS;
        do {
            var achado = encontrarAgora(alvo);
            if (achado != null) {
                return achado;
            }
            pagina().waitForTimeout(150);
        } while (System.currentTimeMillis() < limite);
        throw new com.microsoft.playwright.TimeoutError("Elemento não encontrado: " + alvo);
    }

    /** Procura uma vez, sem esperar. Devolve null se ainda não está visível na tela. */
    public Locator encontrarAgora(String alvo) {
        var p = pagina();
        var a = alvo.trim();
        var visivel = new Locator.FilterOptions().setVisible(true);
        List<Locator> tentativas = PARECE_CSS.matcher(a).matches()
                ? List.of(p.locator(a))
                : List.of(
                        p.getByLabel(a, new Page.GetByLabelOptions().setExact(true)),
                        p.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName(a).setExact(true)),
                        p.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName(a).setExact(true)),
                        p.getByLabel(a),
                        p.getByPlaceholder(a),
                        p.getByText(a, new Page.GetByTextOptions().setExact(true)),
                        p.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName(a)),
                        p.getByText(a));
        for (var l : tentativas) {
            var filtrado = l.filter(visivel);
            if (filtrado.count() > 0) {
                return filtrado.first();
            }
        }
        return null;
    }

    public byte[] print() {
        if (pagina == null || pagina.isClosed()) {
            return null;
        }
        try {
            return pagina.screenshot(new Page.ScreenshotOptions().setType(ScreenshotType.JPEG).setQuality(60).setTimeout(5_000));
        } catch (RuntimeException e) {
            return null;
        }
    }

    @Override
    public void close() {
        try {
            if (contexto != null) {
                contexto.close();
            }
            if (browser != null) {
                browser.close();
            }
        } finally {
            if (playwright != null) {
                playwright.close();
            }
            pagina = null;
        }
    }
}
