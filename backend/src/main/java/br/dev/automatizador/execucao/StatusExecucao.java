package br.dev.automatizador.execucao;

public enum StatusExecucao {
    NA_FILA, RODANDO, SUCESSO, PARCIAL, FALHA, CANCELADA;

    public boolean terminada() {
        return this != NA_FILA && this != RODANDO;
    }
}
