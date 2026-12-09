package br.dev.automatizador.motor.blocos;

import java.util.List;

import org.springframework.stereotype.Component;

import com.microsoft.playwright.Page;

import br.dev.automatizador.motor.Bloco;
import br.dev.automatizador.motor.Contexto;
import br.dev.automatizador.motor.DefinicaoBloco;
import br.dev.automatizador.motor.DefinicaoBloco.Campo;
import br.dev.automatizador.motor.FalhaPasso;
import br.dev.automatizador.motor.Resultado;
import br.dev.automatizador.robo.Fluxo.No;

@Component
public class BlocoAbrirPagina implements Bloco {

    @Override
    public DefinicaoBloco definicao() {
        return new DefinicaoBloco("abrir_pagina", "Abrir página", "Navegador",
                "Abre um endereço no navegador do robô.", "globe",
                List.of(Campo.texto("url", "Endereço", true, "Ex.: https://sistema.com.br/login")),
                DefinicaoBloco.SAIDA_UNICA, 3, true);
    }

    @Override
    public Resultado executar(No no, Contexto ctx) {
        var url = ctx.endereco(ctx.texto(no, "url"));
        var resposta = ctx.navegador().pagina().navigate(url, new Page.NavigateOptions().setTimeout(20_000));
        if (resposta != null && resposta.status() >= 500) {
            throw new FalhaPasso("O site respondeu " + resposta.status() + " (fora do ar ou instável)");
        }
        if (resposta != null && resposta.status() >= 400) {
            throw new FalhaPasso("O site respondeu " + resposta.status() + " (página não encontrada ou sem acesso)", false);
        }
        var titulo = ctx.navegador().pagina().title();
        return Resultado.ok("Abriu " + (titulo.isBlank() ? url : "\"" + titulo + "\""));
    }
}
