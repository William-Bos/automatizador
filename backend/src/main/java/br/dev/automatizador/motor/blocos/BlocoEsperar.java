package br.dev.automatizador.motor.blocos;

import java.util.List;

import org.springframework.stereotype.Component;


import br.dev.automatizador.motor.Bloco;
import br.dev.automatizador.motor.Contexto;
import br.dev.automatizador.motor.DefinicaoBloco;
import br.dev.automatizador.motor.DefinicaoBloco.Campo;
import br.dev.automatizador.motor.Resultado;
import br.dev.automatizador.robo.Fluxo.No;

@Component
public class BlocoEsperar implements Bloco {

    @Override
    public DefinicaoBloco definicao() {
        return new DefinicaoBloco("esperar", "Esperar", "Navegador",
                "Espera algo aparecer na tela, ou alguns segundos.", "hourglass",
                List.of(Campo.texto("alvo", "Esperar aparecer", false, "Texto que deve aparecer. Deixe vazio para esperar só o tempo."),
                        Campo.numero("segundos", "Segundos", 2, "Tempo máximo (ou fixo, se não tiver texto)")),
                DefinicaoBloco.SAIDA_UNICA, 1, true);
    }

    @Override
    public Resultado executar(No no, Contexto ctx) {
        var alvo = ctx.texto(no, "alvo");
        int segundos = Math.max(1, Math.min(60, no.inteiro("segundos", 2)));
        if (alvo.isBlank()) {
            ctx.navegador().pagina().waitForTimeout(segundos * 1000.0);
            return Resultado.ok("Esperou " + segundos + " s");
        }
        long limite = System.currentTimeMillis() + segundos * 1000L;
        while (ctx.navegador().encontrarAgora(alvo) == null) {
            if (System.currentTimeMillis() > limite) {
                throw new br.dev.automatizador.motor.FalhaPasso("\"" + alvo + "\" não apareceu na tela em " + segundos + " s");
            }
            ctx.navegador().pagina().waitForTimeout(200);
        }
        return Resultado.ok("\"" + alvo + "\" apareceu na tela");
    }
}
